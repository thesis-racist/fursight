import { createClient } from "@supabase/supabase-js";
import type { SupabaseClient } from "@supabase/supabase-js";
import {
  type ChatRequest,
  isJsonContentType,
  readChatRequest,
} from "./request.ts";
import {
  buildProviderMessages,
  type HistoryMessage,
  type LogContext,
  type PetContext,
} from "./prompt.ts";

import { requestProviderCompletion } from "./provider.ts";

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
const MAX_LOGS = 12;
const MAX_HISTORY_MESSAGES = 12;
const DEFAULT_REQUESTS_PER_HOUR = 20;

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

  const body = await readChatRequest(request);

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
      historySaved: true,
      replayed: true,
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

  const { data: allowed, error: quotaError } = await adminClient.rpc(
    "consume_ai_quota",
    {
      p_user_id: user.id,
      p_limit: requestLimit,
    },
  );

  if (quotaError) {
    return jsonResponse(
      { error: "Service unavailable" },
      503,
    );
  }

  if (allowed !== true) {
    return jsonResponse(
      { error: "Rate limit exceeded" },
      429,
    );
  }

  const contextResult = await loadPetCareContext(
    userClient,
    body.value,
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

  const baseUrl = Deno.env.get("PHI_BASE_URL") ?? "";

  const model = Deno.env.get("PHI_MODEL") ??
    "Phi-4-mini-instruct";

  if (!apiKey || !baseUrl) {
    return jsonResponse(
      { error: "Service unavailable" },
      503,
    );
  }

  const providerPayload = {
    model,
    messages: buildProviderMessages(
      body.value.userMessage,
      contextResult.pets,
      contextResult.logs,
      historyResult.messages,
    ),
    temperature: 0.4,
    max_tokens: 500,
  };

  const providerResult = await requestProviderCompletion({
    baseUrl,
    apiKey,
    payload: providerPayload,
  });

  if (!providerResult.ok) {
    return jsonResponse(
      { error: "AI service unavailable" },
      providerResult.status,
    );
  }

  const normalizedReply = providerResult.reply;
  let conversationId = body.value.conversationId;

  if (body.value.persistHistory) {
    const exchangeId = body.value.requestId ??
      crypto.randomUUID();

    const {
      data: persistedConversationId,
      error: persistenceError,
    } = await adminClient.rpc(
      "persist_chat_exchange",
      {
        p_user_id: user.id,
        p_conversation_id: body.value.conversationId,
        p_exchange_id: exchangeId,
        p_context_pet_ids: contextResult.pets.map(
          (pet) => pet.id,
        ),
        p_user_message: body.value.userMessage,
        p_assistant_message: normalizedReply,
        p_provider_model: model,
      },
    );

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
  }

  return jsonResponse({
    reply: normalizedReply,
    conversationId,
    historySaved: body.value.persistHistory,
  });
});

async function loadPersistedExchange(
  userClient: AppClient,
  input: ChatRequest,
): Promise<
  | {
    ok: true;
    exchange: {
      conversationId: string;
      reply: string;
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
      "conversation_id,role,content,created_at",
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
    },
  };
}

async function loadPetCareContext(
  userClient: AppClient,
  input: ChatRequest,
): Promise<
  | {
    ok: true;
    pets: PetContext[];
    logs: LogContext[];
  }
  | {
    ok: false;
    error: string;
    status: number;
  }
> {
  let petQuery = userClient
    .from("pets")
    .select(
      "id,species,name,breed,sex,birth_date_millis,weight_kg,vaccinated",
    )
    .limit(MAX_PETS);

  if (input.selectedPetIds.length > 0) {
    petQuery = petQuery.in(
      "id",
      input.selectedPetIds,
    );
  }

  const {
    data: petRows,
    error: petError,
  } = await petQuery;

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

  if (
    input.selectedPetIds.length > 0 &&
    pets.length !== input.selectedPetIds.length
  ) {
    return {
      ok: false,
      error: "Invalid pet context",
      status: 400,
    };
  }

  const contextPetIds = input.selectedPetIds.length > 0
    ? input.selectedPetIds
    : pets.map((pet) => pet.id);

  if (contextPetIds.length === 0) {
    return {
      ok: true,
      pets: [],
      logs: [],
    };
  }

  const {
    data: logRows,
    error: logError,
  } = await userClient
    .from("health_logs")
    .select(
      "pet_id,logged_on,log_type,category_code,numeric_value,unit,note,created_at",
    )
    .in("pet_id", contextPetIds)
    .order("logged_on", {
      ascending: false,
    })
    .order("created_at", {
      ascending: false,
    })
    .limit(MAX_LOGS);

  if (logError || !Array.isArray(logRows)) {
    return {
      ok: false,
      error: "Service unavailable",
      status: 503,
    };
  }

  return {
    ok: true,
    pets,
    logs: logRows
      .map(toLogContext)
      .filter(
        (log): log is LogContext => log !== null,
      ),
  };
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
    typeof value.birth_date_millis !== "number" ||
    typeof value.vaccinated !== "boolean"
  ) {
    return null;
  }

  const weightKg = value.weight_kg === null
    ? null
    : typeof value.weight_kg === "number"
    ? value.weight_kg
    : null;

  return {
    id: value.id,
    species: value.species,
    name: value.name,
    breed: value.breed,
    sex: value.sex,
    birthDateMillis: value.birth_date_millis,
    weightKg,
    vaccinated: value.vaccinated,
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
    typeof value.log_type !== "string" ||
    typeof value.note !== "string"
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
    note: value.note,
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
