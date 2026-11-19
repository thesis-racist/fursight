import { createClient } from "@supabase/supabase-js";
import type { SupabaseClient } from "@supabase/supabase-js";
import {
  type ChatRequest,
  isJsonContentType,
  readChatRequest,
} from "./request.ts";
import {
  buildContext,
  buildProviderMessages,
  cleanReply,
  type ConditionContext,
  type ContextScope,
  ensureHealthDisclaimer,
  type HistoryMessage,
  type LogContext,
  type MedicalRecordContext,
  type PetContext,
} from "./prompt.ts";
import { matchPetNameIds } from "./petMatch.ts";
import {
  type CheckRow,
  checkWords,
  computePetHealth,
  type PetHealth,
  trimDailyLogs,
} from "./healthState.ts";

import { requestSpaceCompletion } from "./provider.ts";
import {
  assessmentForHealth,
  assessmentMessages,
  urgentAssessment,
} from "./assessment.ts";
import {
  buildKnowledgeQuery,
  findKnowledgePassages,
  formatCitation,
  formatReferenceNotes,
} from "./knowledge.ts";

// CreateClient's inferred return type is SupabaseClient<any, "public", ...>,
// which does not match ReturnType<typeof createClient> (unknown, never schema).
// Use a loose alias so RPC arguments and row reads are typed as any.
// deno-lint-ignore no-explicit-any
type AppClient = SupabaseClient<any, any, any, any, any>;

const corsHeaders = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers":
    "authorization, x-client-info, apikey, content-type",
  "Access-Control-Allow-Methods": "POST, OPTIONS",
};

const noStoreHeaders = {
  "Cache-Control": "private, no-store, max-age=0",
  "Pragma": "no-cache",
};

const responseHeaders = {
  ...corsHeaders,
  ...noStoreHeaders,
  "Content-Type": "application/json",
};

const preflightHeaders = {
  ...corsHeaders,
  ...noStoreHeaders,
};

const MAX_PETS = 20;
// Context budget. These ceilings guard the model's finite context window
// rather than restrict data on purpose — they are deliberately generous so a
// pet's full recent history reaches the model while a pet with an unusually
// large log/record history cannot overflow the prompt.
const MAX_LOGS = 60;
const MAX_LOGS_PER_PET = 40;
const MAX_LOG_FETCH = 200;
const MAX_RECORDS = 60;
const MAX_CONDITIONS = 100;
const MAX_HISTORY_MESSAGES = 12;
// Fourteen days of the three daily checks for up to MAX_PETS pets, with room for repeats.
const HEALTH_WINDOW_DAYS = 14;
const MAX_HEALTH_ROWS = 1000;
// Raw daily-check logs older than this are left out when the pet has a health state,
// because the 14-day state already summarises them. Fewer lines help the small model.
const RAW_DAILY_LOG_DAYS = 3;
// Provider retry: only a failure within 40 s is retried, within a 110 s total budget.
const RETRY_IF_FAILED_WITHIN_MILLIS = 40_000;
const RETRY_DELAY_MILLIS = 1_500;
const TOTAL_PROVIDER_BUDGET_MILLIS = 110_000;
const DEFAULT_REQUESTS_PER_HOUR = 20;
const CURRENT_TERMS_VERSION = 1;
const CURRENT_FURI_CONSENT_VERSION = 1;
const ASSESSMENT_CACHE_VERSION = 2;

Deno.serve(async (request) => {
  if (request.method === "OPTIONS") {
    return new Response(null, {
      status: 204,
      headers: preflightHeaders,
    });
  }

  if (request.method !== "POST") {
    return jsonResponse(
      { error: "Method not allowed" },
      405,
      { Allow: "POST, OPTIONS" },
    );
  }

  if (!isJsonContentType(request)) {
    return jsonResponse(
      { error: "Unsupported media type" },
      415,
    );
  }

  const authorization = request.headers.get("Authorization");

  if (!authorization) {
    return jsonResponse(
      { error: "Unauthorized" },
      401,
    );
  }

  const supabaseUrl = Deno.env.get("SUPABASE_URL") ?? "";

  const anonKey = Deno.env.get("SUPABASE_ANON_KEY") ?? "";

  const serviceRoleKey = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY") ?? "";

  if (
    !supabaseUrl ||
    !anonKey ||
    !serviceRoleKey
  ) {
    return jsonResponse(
      { error: "Service unavailable" },
      503,
    );
  }

  const userClient = createClient(
    supabaseUrl,
    anonKey,
    {
      global: {
        headers: {
          Authorization: authorization,
        },
      },
      auth: {
        autoRefreshToken: false,
        persistSession: false,
      },
    },
  );

  const {
    data: { user },
    error: userError,
  } = await userClient.auth.getUser();

  if (userError || !user) {
    return jsonResponse(
      { error: "Unauthorized" },
      401,
    );
  }

  const path = new URL(request.url).pathname;
  const isAutomaticAssessment = path.endsWith("/assessment/automatic");
  const isAssessment = isAutomaticAssessment || path.endsWith("/assessment");
  const body = await readChatRequest(request, isAssessment);

  if (!body.ok) {
    return jsonResponse(
      { error: body.error },
      body.status,
    );
  }

  const replayResult = await loadPersistedExchange(
    userClient,
    body.value,
  );

  if (!replayResult.ok) {
    return jsonResponse(
      { error: replayResult.error },
      replayResult.status,
    );
  }

  if (replayResult.exchange) {
    return jsonResponse({
      reply: replayResult.exchange.reply,
      conversationId: replayResult.exchange.conversationId,
      messageId: replayResult.exchange.messageId,
      historySaved: true,
      replayed: true,
      source: await findSourceCitation(
        userClient,
        replayResult.exchange.messageId,
      ),
    });
  }

  const adminClient = createClient(
    supabaseUrl,
    serviceRoleKey,
    {
      auth: {
        autoRefreshToken: false,
        persistSession: false,
      },
    },
  );

  const requestLimit = parsePositiveInteger(
    Deno.env.get("PHI_REQUESTS_PER_HOUR"),
    DEFAULT_REQUESTS_PER_HOUR,
  );

  if (isAutomaticAssessment) {
    const consentError = await checkAutomaticConsent(userClient, user.id);
    if (consentError) return consentError;
  } else {
    const quotaError = await checkAiQuota(adminClient, user.id, requestLimit);
    if (quotaError) return quotaError;
  }

  const contextResult = await loadPetCareContext(
    userClient,
    body.value,
    isAssessment,
  );

  if (!contextResult.ok) {
    return jsonResponse(
      { error: contextResult.error },
      contextResult.status,
    );
  }

  const historyResult = await loadConversationHistory(
    userClient,
    body.value,
  );

  if (!historyResult.ok) {
    return jsonResponse(
      { error: historyResult.error },
      historyResult.status,
    );
  }

  const apiKey = Deno.env.get("PHI_API_KEY") ?? "";

  const model = "Phi-4-mini-instruct";

  if (isAssessment) {
    const petId = body.value.selectedPetIds[0];
    const health = contextResult.health[petId];
    const urgent = urgentAssessment(health, body.value.today);
    if (urgent) return jsonResponse({ assessment: urgent });
    if (!apiKey || !health) {
      return jsonResponse({ error: "Assessment unavailable" }, 503);
    }
    const context = buildContext(
      contextResult.pets,
      contextResult.logs,
      contextResult.records,
      contextResult.health,
      contextResult.conditions,
      body.value.today,
    );
    const snapshotKey = isAutomaticAssessment
      ? await assessmentSnapshotKey(context, body.value.today)
      : null;
    if (snapshotKey) {
      const { data: cached, error: cacheError } = await adminClient
        .from("furi_assessment_cache")
        .select("assessment")
        .eq("user_id", user.id)
        .eq("pet_id", petId)
        .eq("snapshot_key", snapshotKey)
        .maybeSingle();
      if (cacheError) {
        return jsonResponse({ error: "Assessment unavailable" }, 503);
      }
      const consentError = await checkAutomaticConsent(userClient, user.id);
      if (consentError) return consentError;
      const assessment = cached
        ? assessmentForHealth(
          JSON.stringify(cached.assessment),
          health,
          body.value.today,
        )
        : null;
      if (assessment) return jsonResponse({ assessment });
      // Reserve part of the existing per-user budget for manual requests and chat.
      const quotaError = await checkAiQuota(
        adminClient,
        user.id,
        Math.max(1, Math.floor(requestLimit / 2)),
      );
      if (quotaError) return quotaError;
    }
    const concern = health.concern ?? health.followUps?.[0];
    const sign = concern ? checkWords(concern.type, concern.code) : null;
    const references = sign
      ? await findKnowledgePassages(
        (name, args) => adminClient.rpc(name, args),
        buildKnowledgeQuery(
          `Care guidance for ${sign}`,
          contextResult.pets,
          {},
          "FOCUSED",
        ),
      )
      : [];
    const result = await requestCompletionWithRetry(
      apiKey,
      assessmentMessages(
        context,
        body.value.today,
        formatReferenceNotes(references),
      ),
    );
    if (!result.ok) {
      return jsonResponse({ error: "AI service unavailable" }, result.status);
    }
    const assessment = assessmentForHealth(
      result.reply,
      health,
      body.value.today,
    );
    if (!assessment) {
      return jsonResponse({ error: "Invalid AI assessment" }, 502);
    }
    if (snapshotKey) {
      const consentError = await checkAutomaticConsent(userClient, user.id);
      if (consentError) return consentError;
      const { error: cacheError } = await adminClient.from(
        "furi_assessment_cache",
      )
        .upsert({
          pet_id: petId,
          user_id: user.id,
          snapshot_key: snapshotKey,
          assessment,
          assessed_at: new Date().toISOString(),
        }, { onConflict: "pet_id" });
      if (cacheError) {
        return jsonResponse({ error: "Assessment unavailable" }, 503);
      }
    }
    return jsonResponse({ assessment });
  }

  // Knowledge base: the passages that cover this question become reference notes for the
  // model, and the best one becomes the reply's source line. No passage, no source line.
  const urgentUpdates = contextResult.scope === "FOCUSED"
    ? contextResult.pets.flatMap((pet) => {
      const alert = urgentAssessment(
        contextResult.health[pet.id],
        body.value.today,
      );
      return alert
        ? [`${pet.name}: ${alert.observation} ${alert.nextStep}`]
        : [];
    })
    : [];
  if (!urgentUpdates.length && !apiKey) {
    return jsonResponse({ error: "Service unavailable" }, 503);
  }
  const passages = urgentUpdates.length ? [] : await findKnowledgePassages(
    (name, args) => adminClient.rpc(name, args),
    buildKnowledgeQuery(
      body.value.userMessage,
      contextResult.pets,
      contextResult.health,
      contextResult.scope,
    ),
  );
  const sourceCitation = passages.length > 0
    ? formatCitation(passages[0])
    : null;

  const messages = buildProviderMessages(
    body.value.userMessage,
    contextResult.pets,
    contextResult.logs,
    contextResult.records,
    historyResult.messages,
    contextResult.health,
    contextResult.conditions,
    contextResult.scope,
    body.value.today,
    formatReferenceNotes(passages),
  );

  const providerResult = urgentUpdates.length
    ? { ok: true as const, reply: urgentUpdates.join("\n\n") }
    : await requestCompletionWithRetry(apiKey, messages);

  if (!providerResult.ok) {
    return jsonResponse(
      { error: "AI service unavailable" },
      providerResult.status,
    );
  }

  const normalizedReply = ensureHealthDisclaimer(
    cleanReply(providerResult.reply),
    body.value.userMessage,
  );
  let conversationId = body.value.conversationId;
  let messageId: string | null = null;

  if (body.value.persistHistory) {
    const exchangeId = body.value.requestId ??
      crypto.randomUUID();

    const exchange = {
      p_user_id: user.id,
      p_conversation_id: body.value.conversationId,
      p_exchange_id: exchangeId,
      // Only the pets the owner picked or named, so an overview chat stays "General guidance" in history.
      p_context_pet_ids: contextResult.focusPetIds,
      p_user_message: body.value.userMessage,
      p_assistant_message: normalizedReply,
      p_provider_model: urgentUpdates.length ? "furi-care-rules" : model,
    };
    // A reply with a source line is saved together with it; other replies save as before.
    const {
      data: persistedConversationId,
      error: persistenceError,
    } = sourceCitation
      ? await adminClient.rpc("persist_chat_exchange_with_source", {
        ...exchange,
        p_source_citation: sourceCitation,
      })
      : await adminClient.rpc("persist_chat_exchange", exchange);

    if (
      persistenceError ||
      typeof persistedConversationId !== "string"
    ) {
      return jsonResponse(
        { error: "Service unavailable" },
        503,
      );
    }

    conversationId = persistedConversationId;
    messageId = await findAssistantMessageId(userClient, exchangeId);
  }

  return jsonResponse({
    reply: normalizedReply,
    conversationId,
    messageId,
    historySaved: body.value.persistHistory,
    // The pets this answer was about (picked or named), so the app can label the reply.
    focusPetIds: contextResult.focusPetIds,
    // The knowledge-base passage the answer was based on (book, section, page), or null.
    source: sourceCitation,
  });
});

// The saved assistant message's id, so the app can attach thumbs feedback to it.
// Best-effort: a lookup failure only hides the feedback buttons for this reply.
async function findAssistantMessageId(
  userClient: AppClient,
  exchangeId: string,
): Promise<string | null> {
  const { data, error } = await userClient
    .from("chat_messages")
    .select("id")
    .eq("exchange_id", exchangeId)
    .eq("role", "ASSISTANT")
    .maybeSingle();
  return !error && isRecord(data) && typeof data.id === "string"
    ? data.id
    : null;
}

// The saved source line of a replayed reply. Best-effort and read on its own, so the replay
// check itself never depends on the source column.
async function findSourceCitation(
  userClient: AppClient,
  messageId: string | null,
): Promise<string | null> {
  if (!messageId) return null;
  const { data, error } = await userClient
    .from("chat_messages")
    .select("source_citation")
    .eq("id", messageId)
    .maybeSingle();
  return !error && isRecord(data) && typeof data.source_citation === "string" &&
      data.source_citation.trim()
    ? data.source_citation
    : null;
}

// The shared-GPU Space fails fast while it wakes up or is briefly busy. One quick
// retry recovers most of those without the owner seeing an error. A slow failure is
// not retried, so the whole request stays inside the Edge Function time limit.
async function requestCompletionWithRetry(
  apiKey: string,
  messages: ReturnType<typeof buildProviderMessages>,
) {
  const startedAt = Date.now();
  const first = await requestSpaceCompletion({ apiKey, messages });
  if (first.ok || first.status === 429) return first;
  const elapsed = Date.now() - startedAt;
  if (elapsed > RETRY_IF_FAILED_WITHIN_MILLIS) return first;
  await new Promise((resolve) => setTimeout(resolve, RETRY_DELAY_MILLIS));
  return await requestSpaceCompletion({
    apiKey,
    messages,
    timeoutMillis: TOTAL_PROVIDER_BUDGET_MILLIS - elapsed - RETRY_DELAY_MILLIS,
  });
}

async function loadPersistedExchange(
  userClient: AppClient,
  input: ChatRequest,
): Promise<
  | {
    ok: true;
    exchange: {
      conversationId: string;
      reply: string;
      messageId: string | null;
    } | null;
  }
  | {
    ok: false;
    error: string;
    status: number;
  }
> {
  if (
    !input.persistHistory ||
    !input.requestId
  ) {
    return {
      ok: true,
      exchange: null,
    };
  }

  const {
    data: rows,
    error,
  } = await userClient
    .from("chat_messages")
    .select(
      "id,conversation_id,role,content,created_at",
    )
    .eq(
      "exchange_id",
      input.requestId,
    )
    .order("created_at", {
      ascending: true,
    });

  if (error || !Array.isArray(rows)) {
    return {
      ok: false,
      error: "Service unavailable",
      status: 503,
    };
  }

  if (rows.length === 0) {
    return {
      ok: true,
      exchange: null,
    };
  }

  const userRow = rows.find(
    (row) =>
      isRecord(row) &&
      row.role === "USER",
  );

  const assistantRow = rows.find(
    (row) =>
      isRecord(row) &&
      row.role === "ASSISTANT",
  );

  if (
    !isRecord(userRow) ||
    !isRecord(assistantRow) ||
    typeof userRow.content !== "string" ||
    typeof assistantRow.content !== "string" ||
    typeof assistantRow.conversation_id !== "string"
  ) {
    return {
      ok: false,
      error: "Service unavailable",
      status: 503,
    };
  }

  if (
    userRow.content.trim() !==
      input.userMessage
  ) {
    return {
      ok: false,
      error: "Request identifier was already used",
      status: 400,
    };
  }

  if (
    input.conversationId &&
    input.conversationId !==
      assistantRow.conversation_id
  ) {
    return {
      ok: false,
      error: "Request identifier does not match the conversation",
      status: 400,
    };
  }

  return {
    ok: true,
    exchange: {
      conversationId: assistantRow.conversation_id,
      reply: assistantRow.content,
      messageId: typeof assistantRow.id === "string" ? assistantRow.id : null,
    },
  };
}

async function loadPetCareContext(
  userClient: AppClient,
  input: ChatRequest,
  isAssessment = false,
): Promise<
  | {
    ok: true;
    scope: ContextScope;
    /** Pets the owner picked or named; saved with the conversation. Empty for an overview. */
    focusPetIds: string[];
    pets: PetContext[];
    logs: LogContext[];
    records: MedicalRecordContext[];
    health: Record<string, PetHealth>;
    conditions: Record<string, ConditionContext[]>;
  }
  | {
    ok: false;
    error: string;
    status: number;
  }
> {
  // Load a lightweight (id, name) list of the user's pets (RLS scopes this to
  // the authenticated user) to resolve pets mentioned by name. This is
  // best-effort for name matching only; it is capped and not used to validate
  // the explicit selection, so a user with more pets than the cap can still
  // select any owned pet below.
  const {
    data: nameRows,
    error: nameError,
  } = await userClient
    .from("pets")
    .select("id,name")
    .limit(MAX_PETS);

  if (nameError || !Array.isArray(nameRows)) {
    return {
      ok: false,
      error: "Service unavailable",
      status: 503,
    };
  }

  const namedPets = nameRows
    .filter(isRecord)
    .flatMap((row) =>
      typeof row.id === "string" && typeof row.name === "string"
        ? [{ id: row.id, name: row.name }]
        : []
    );

  // Union the explicit selection with any pets mentioned by name.
  const matchedPetIds = isAssessment
    ? []
    : matchPetNameIds(input.userMessage, namedPets);

  const focusPetIds = [
    ...new Set([
      ...input.selectedPetIds,
      ...matchedPetIds,
    ]),
  ];

  // General guidance with no pet picked or named looks at the whole household in brief
  // (owner decision, 2026-11-12); naming or picking a pet narrows it to those pets.
  const scope: ContextScope = focusPetIds.length > 0
    ? "FOCUSED"
    : namedPets.length > 0
    ? "OVERVIEW"
    : "GENERAL";
  const contextPetIds = scope === "OVERVIEW"
    ? namedPets.map((pet) => pet.id)
    : focusPetIds;

  if (scope === "GENERAL") {
    return {
      ok: true,
      scope,
      focusPetIds: [],
      pets: [],
      logs: [],
      records: [],
      health: {},
      conditions: {},
    };
  }

  // Authoritatively fetch the context pets by id. RLS returns only rows the
  // user owns, so this both loads the full profile and validates ownership.
  const {
    data: petRows,
    error: petError,
  } = await userClient
    .from("pets")
    .select(
      "id,species,name,breed,sex,birth_date_millis,weight_kg,vaccinated,reproductive_status",
    )
    .in("id", contextPetIds)
    .limit(contextPetIds.length);

  if (petError || !Array.isArray(petRows)) {
    return {
      ok: false,
      error: "Service unavailable",
      status: 503,
    };
  }

  const pets = petRows
    .map(toPetContext)
    .filter(
      (pet): pet is PetContext => pet !== null,
    );

  // Every explicitly selected id must resolve to an owned pet.
  const resolvedPetIds = new Set(pets.map((pet) => pet.id));

  if (
    input.selectedPetIds.some((id) => !resolvedPetIds.has(id))
  ) {
    return {
      ok: false,
      error: "Invalid pet context",
      status: 400,
    };
  }

  const today = input.today;
  let logs: LogContext[] = [];

  // The overview leaves raw logs out: each pet's health state already summarises them.
  if (scope === "FOCUSED") {
    let logQuery = userClient
      .from("health_logs")
      .select(
        isAssessment
          ? "pet_id,logged_on,log_type,category_code,numeric_value,unit,created_at"
          : "pet_id,logged_on,log_type,category_code,numeric_value,unit,note,created_at",
      )
      .in("pet_id", contextPetIds);
    if (isAssessment) {
      const start = new Date(`${today}T00:00:00Z`);
      start.setUTCDate(start.getUTCDate() - HEALTH_WINDOW_DAYS + 1);
      logQuery = logQuery.gte("logged_on", start.toISOString().slice(0, 10))
        .lte("logged_on", today);
    }
    const { data: logRows, error: logError } = await logQuery
      .order("logged_on", {
        ascending: false,
      })
      .order("created_at", {
        ascending: false,
      })
      .limit(MAX_LOG_FETCH);

    if (logError || !Array.isArray(logRows)) {
      return {
        ok: false,
        error: "Service unavailable",
        status: 503,
      };
    }

    logs = capLogsPerPet(
      logRows
        .map(toLogContext)
        .filter(
          (log): log is LogContext => log !== null,
        ),
    );
  }

  let recordQuery = userClient
    .from("medical_records")
    .select(
      isAssessment
        ? "pet_id,record_type,title,occurred_on,next_due_on,status,resolved_on"
        : "pet_id,record_type,title,occurred_on,provider_name,next_due_on,notes,status,resolved_on",
    )
    .in("pet_id", contextPetIds);
  // The overview needs only what is current: ongoing illness or medication and coming care.
  if (scope === "OVERVIEW") {
    // Overdue dates stay in: an overdue vaccination lowers the health state.
    recordQuery = recordQuery.or("status.eq.ONGOING,next_due_on.not.is.null");
  }
  const {
    data: recordRows,
    error: recordError,
  } = await recordQuery
    .order("occurred_on", {
      ascending: false,
    })
    .order("created_at", {
      ascending: false,
    })
    .limit(MAX_RECORDS);

  if (recordError || !Array.isArray(recordRows)) {
    return {
      ok: false,
      error: "Service unavailable",
      status: 503,
    };
  }

  const records = recordRows
    .map(toMedicalRecordContext)
    .filter(
      (record): record is MedicalRecordContext => record !== null,
    );

  // Use the same health inputs in chat and assessment, independent of the prompt's log cap.
  const healthLogs = await loadVaccineLogs(userClient, contextPetIds);
  const health = await loadPetHealth(
    userClient,
    pets,
    healthLogs,
    records,
    today,
  );
  if (scope === "FOCUSED" && pets.some((pet) => !health[pet.id])) {
    return { ok: false, error: "Service unavailable", status: 503 };
  }
  const conditions = await loadPetConditions(userClient, pets);

  return {
    ok: true,
    scope,
    focusPetIds: scope === "FOCUSED" ? pets.map((pet) => pet.id) : [],
    pets,
    logs: isAssessment ? logs : trimDailyLogs(
      logs,
      health,
      today,
      RAW_DAILY_LOG_DAYS,
    ),
    records,
    health,
    conditions,
  };
}

// Active special conditions the owner shares with FurSight AI (on by default, per
// condition). Only the name, category, severity and avoid list are read; free-text notes
// are never sent to the model. Best-effort: on failure the chat answers without them.
async function loadPetConditions(
  userClient: AppClient,
  pets: PetContext[],
): Promise<Record<string, ConditionContext[]>> {
  if (pets.length === 0) return {};
  const { data, error } = await userClient
    .from("pet_conditions")
    .select("pet_id,category,name,severity,avoid")
    .in("pet_id", pets.map((pet) => pet.id))
    .eq("status", "ACTIVE")
    .eq("share_with_ai", true)
    .limit(MAX_CONDITIONS);
  if (error || !Array.isArray(data)) return {};
  const byPet: Record<string, ConditionContext[]> = {};
  for (const row of data.filter(isRecord)) {
    if (typeof row.pet_id !== "string" || typeof row.name !== "string") {
      continue;
    }
    (byPet[row.pet_id] ??= []).push({
      category: typeof row.category === "string" ? row.category : "OTHER",
      name: row.name,
      severity: typeof row.severity === "string" ? row.severity : null,
      avoid: typeof row.avoid === "string" ? row.avoid : "",
    });
  }
  return byPet;
}

// The daily checks of the last 14 days, loaded separately from the capped log list so each
// pet's tone is computed from its full fortnight. Codes only; notes are never selected here.
async function loadPetHealth(
  userClient: AppClient,
  pets: PetContext[],
  logs: LogContext[],
  records: MedicalRecordContext[],
  today: string,
): Promise<Record<string, PetHealth>> {
  if (pets.length === 0) return {};
  const since = new Date(`${today}T00:00:00Z`);
  since.setUTCDate(since.getUTCDate() - (HEALTH_WINDOW_DAYS - 1));

  const { data, error } = await userClient
    .from("health_logs")
    .select("pet_id,logged_on,log_type,category_code,created_at")
    .in("pet_id", pets.map((pet) => pet.id))
    .in("log_type", ["APPETITE", "STOOL", "ENERGY"])
    .gte("logged_on", since.toISOString().slice(0, 10))
    .lte("logged_on", today)
    .order("logged_on", { ascending: false })
    .order("created_at", { ascending: false })
    .limit(MAX_HEALTH_ROWS);

  if (error || !Array.isArray(data)) return {};

  const rows: CheckRow[] = data.filter(isRecord).flatMap((row) =>
    typeof row.pet_id === "string" && typeof row.logged_on === "string" &&
      typeof row.log_type === "string"
      ? [{
        petId: row.pet_id,
        loggedOn: row.logged_on,
        type: row.log_type,
        categoryCode: typeof row.category_code === "string"
          ? row.category_code
          : null,
        createdAt: typeof row.created_at === "string" ? row.created_at : "",
      }]
      : []
  );

  return Object.fromEntries(
    pets.map((pet) => [
      pet.id,
      computePetHealth(
        pet,
        rows,
        today,
        records.flatMap((record) =>
          record.petId === pet.id && record.recordType === "VACCINATION" &&
            record.nextDueOn !== null
            ? [record.nextDueOn]
            : []
        ),
        logs.some((log) => log.petId === pet.id && log.type === "VACCINE"),
      ),
    ]),
  );
}

// One vaccine log per pet is enough for the health state. Best-effort: on failure the
// state is computed without it.
async function loadVaccineLogs(
  userClient: AppClient,
  petIds: string[],
): Promise<LogContext[]> {
  const { data, error } = await userClient
    .from("health_logs")
    .select(
      "pet_id,logged_on,log_type,category_code,numeric_value,unit,created_at",
    )
    .in("pet_id", petIds)
    .eq("log_type", "VACCINE")
    .limit(MAX_LOG_FETCH);
  if (error || !Array.isArray(data)) return [];
  return data.map(toLogContext).filter((log): log is LogContext =>
    log !== null
  );
}

// Keeps the overall log budget bounded while guaranteeing each pet in context
// gets its own recent logs, so one pet cannot crowd out another.
function capLogsPerPet(
  logs: LogContext[],
): LogContext[] {
  const perPetCounts = new Map<string, number>();
  const capped: LogContext[] = [];

  for (const log of logs) {
    if (capped.length >= MAX_LOGS) {
      break;
    }

    const count = perPetCounts.get(log.petId) ?? 0;

    if (count >= MAX_LOGS_PER_PET) {
      continue;
    }

    perPetCounts.set(log.petId, count + 1);
    capped.push(log);
  }

  return capped;
}

async function loadConversationHistory(
  userClient: AppClient,
  input: ChatRequest,
): Promise<
  | {
    ok: true;
    messages: HistoryMessage[];
  }
  | {
    ok: false;
    error: string;
    status: number;
  }
> {
  if (!input.conversationId) {
    return {
      ok: true,
      messages: [],
    };
  }

  const {
    data: conversation,
    error: conversationError,
  } = await userClient
    .from("chat_conversations")
    .select("id")
    .eq("id", input.conversationId)
    .maybeSingle();

  if (
    conversationError ||
    !conversation
  ) {
    return {
      ok: false,
      error: "Conversation not found",
      status: 404,
    };
  }

  const {
    data: messageRows,
    error: messageError,
  } = await userClient
    .from("chat_messages")
    .select("role,content,created_at")
    .eq(
      "conversation_id",
      input.conversationId,
    )
    .order("created_at", {
      ascending: false,
    })
    .limit(MAX_HISTORY_MESSAGES);

  if (
    messageError ||
    !Array.isArray(messageRows)
  ) {
    return {
      ok: false,
      error: "Service unavailable",
      status: 503,
    };
  }

  const messages = messageRows
    .slice()
    .reverse()
    .map((row) => {
      if (
        !isRecord(row) ||
        (
          row.role !== "USER" &&
          row.role !== "ASSISTANT"
        ) ||
        typeof row.content !== "string"
      ) {
        return null;
      }

      return {
        role: row.role,
        content: row.content,
      } as HistoryMessage;
    })
    .filter(
      (
        message,
      ): message is HistoryMessage => message !== null,
    );

  return {
    ok: true,
    messages,
  };
}

function toPetContext(
  value: unknown,
): PetContext | null {
  if (!isRecord(value)) {
    return null;
  }

  if (
    typeof value.id !== "string" ||
    typeof value.species !== "string" ||
    typeof value.name !== "string" ||
    typeof value.breed !== "string" ||
    typeof value.sex !== "string" ||
    typeof value.birth_date_millis !== "number"
  ) {
    return null;
  }

  const weightKg = value.weight_kg === null
    ? null
    : typeof value.weight_kg === "number"
    ? value.weight_kg
    : null;

  const reproductiveStatus = typeof value.reproductive_status === "string"
    ? value.reproductive_status
    : null;

  return {
    id: value.id,
    species: value.species,
    name: value.name,
    breed: value.breed,
    sex: value.sex,
    birthDateMillis: value.birth_date_millis,
    weightKg,
    vaccinated: value.vaccinated === true,
    reproductiveStatus,
  };
}

function toMedicalRecordContext(
  value: unknown,
): MedicalRecordContext | null {
  if (!isRecord(value)) {
    return null;
  }

  if (
    typeof value.pet_id !== "string" ||
    typeof value.record_type !== "string" ||
    typeof value.title !== "string" ||
    typeof value.occurred_on !== "string"
  ) {
    return null;
  }

  return {
    petId: value.pet_id,
    recordType: value.record_type,
    title: value.title,
    occurredOn: value.occurred_on,
    providerName: typeof value.provider_name === "string"
      ? value.provider_name
      : null,
    nextDueOn: typeof value.next_due_on === "string" ? value.next_due_on : null,
    notes: typeof value.notes === "string" ? value.notes : "",
    status: typeof value.status === "string" ? value.status : null,
    resolvedOn: typeof value.resolved_on === "string"
      ? value.resolved_on
      : null,
  };
}

function toLogContext(
  value: unknown,
): LogContext | null {
  if (!isRecord(value)) {
    return null;
  }

  if (
    typeof value.pet_id !== "string" ||
    typeof value.logged_on !== "string" ||
    typeof value.log_type !== "string"
  ) {
    return null;
  }

  return {
    petId: value.pet_id,
    loggedOn: value.logged_on,
    type: value.log_type,
    categoryCode: typeof value.category_code === "string"
      ? value.category_code
      : null,
    numericValue: typeof value.numeric_value === "number"
      ? value.numeric_value
      : value.numeric_value === null
      ? null
      : Number(value.numeric_value),
    unit: typeof value.unit === "string" ? value.unit : null,
    note: typeof value.note === "string" ? value.note : "",
  };
}

function isRecord(
  value: unknown,
): value is Record<string, unknown> {
  return (
    typeof value === "object" &&
    value !== null &&
    !Array.isArray(value)
  );
}

async function checkAutomaticConsent(
  client: AppClient,
  ownerId: string,
): Promise<Response | null> {
  const { data, error } = await client.from("account_agreements")
    .select("terms_version,furi_consent_version,automatic_furi")
    .eq("user_id", ownerId)
    .maybeSingle();
  if (error) return jsonResponse({ error: "Assessment unavailable" }, 503);
  const allowed = data?.terms_version === CURRENT_TERMS_VERSION &&
    data?.furi_consent_version === CURRENT_FURI_CONSENT_VERSION &&
    data?.automatic_furi === true;
  return allowed
    ? null
    : jsonResponse({ error: "Automatic assessment is turned off" }, 403);
}

async function checkAiQuota(
  client: AppClient,
  ownerId: string,
  limit: number,
): Promise<Response | null> {
  const { data, error } = await client.rpc("consume_ai_quota", {
    p_user_id: ownerId,
    p_limit: limit,
  });
  if (error) return jsonResponse({ error: "Service unavailable" }, 503);
  return data === true
    ? null
    : jsonResponse({ error: "Rate limit exceeded" }, 429);
}

async function assessmentSnapshotKey(
  context: string,
  today: string,
): Promise<string> {
  const bytes = new TextEncoder().encode(
    JSON.stringify([ASSESSMENT_CACHE_VERSION, today, context]),
  );
  const digest = await crypto.subtle.digest("SHA-256", bytes);
  return Array.from(
    new Uint8Array(digest),
    (byte) => byte.toString(16).padStart(2, "0"),
  ).join("");
}

function parsePositiveInteger(
  value: string | undefined,
  fallback: number,
): number {
  const parsed = Number.parseInt(value ?? "", 10);

  return (
      Number.isFinite(parsed) &&
      parsed > 0
    )
    ? parsed
    : fallback;
}

function jsonResponse(
  body: Record<string, unknown>,
  status = 200,
  extraHeaders: Record<string, string> = {},
): Response {
  return new Response(
    JSON.stringify(body),
    {
      status,
      headers: {
        ...responseHeaders,
        ...extraHeaders,
      },
    },
  );
}
