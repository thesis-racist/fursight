import { createClient } from "@supabase/supabase-js";
import type { SupabaseClient } from "@supabase/supabase-js";

// See pet-care-chat: a loose client alias keeps RPC arguments and row reads typed
// as any instead of the unknown/never schema that ReturnType<typeof createClient>
// resolves to under TypeScript.
// deno-lint-ignore no-explicit-any
type AppClient = SupabaseClient<any, any, any, any, any>;

type ServiceAccount = {
  project_id: string;
  client_email: string;
  private_key: string;
  token_uri?: string;
};

type PushClaim = {
  delivery_id: string;
  registration_id: string;
  fcm_token: string;
  notification_id: string;
  notification_type: string;
  title: string;
  message: string;
  due_on: string | null;
  delivery_attempt: number;
};

type DispatchResult = {
  sent: number;
  retrying: number;
  failed: number;
  completionErrors: number;
};

const jsonHeaders = {
  "Content-Type": "application/json",
  "Cache-Control": "private, no-store, max-age=0",
};

const DEFAULT_BATCH_SIZE = 20;
const MAX_BATCH_SIZE = 50;
const SEND_CONCURRENCY = 5;
const OAUTH_SCOPE = "https://www.googleapis.com/auth/firebase.messaging";

Deno.serve(async (request) => {
  if (request.method !== "POST") {
    return jsonResponse(
      { error: "Method not allowed" },
      405,
    );
  }

  const expectedSecret = Deno.env.get("PUSH_DISPATCH_SECRET") ?? "";

  const suppliedSecret = request.headers.get(
    "x-fursight-dispatch-secret",
  ) ?? "";

  if (
    !expectedSecret ||
    !constantTimeEquals(
      suppliedSecret,
      expectedSecret,
    )
  ) {
    return jsonResponse(
      { error: "Unauthorized" },
      401,
    );
  }

  const supabaseUrl = Deno.env.get("SUPABASE_URL") ?? "";

  const serviceRoleKey = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY") ?? "";

  const serviceAccountJson = Deno.env.get(
    "FIREBASE_SERVICE_ACCOUNT_JSON",
  ) ?? "";

  if (
    !supabaseUrl ||
    !serviceRoleKey ||
    !serviceAccountJson
  ) {
    return jsonResponse(
      { error: "Service unavailable" },
      503,
    );
  }

  const serviceAccount = parseServiceAccount(serviceAccountJson);

  if (!serviceAccount) {
    return jsonResponse(
      { error: "Service unavailable" },
      503,
    );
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

  const batchSize = parseBatchSize(
    Deno.env.get("PUSH_DISPATCH_BATCH_SIZE"),
  );

  const { data, error } = await adminClient.rpc(
    "claim_push_deliveries",
    {
      p_limit: batchSize,
      p_now: new Date().toISOString(),
    },
  );

  if (
    error ||
    !Array.isArray(data)
  ) {
    return jsonResponse(
      { error: "Service unavailable" },
      503,
    );
  }

  const claims = data
    .map(toPushClaim)
    .filter(
      (claim): claim is PushClaim => claim !== null,
    );

  if (claims.length === 0) {
    return jsonResponse({
      claimed: 0,
      sent: 0,
      retrying: 0,
      failed: 0,
    });
  }

  let accessToken: string;

  try {
    accessToken = await createFirebaseAccessToken(
      serviceAccount,
    );
  } catch (_) {
    return jsonResponse(
      { error: "Service unavailable" },
      503,
    );
  }

  const result: DispatchResult = {
    sent: 0,
    retrying: 0,
    failed: 0,
    completionErrors: 0,
  };

  for (
    let start = 0;
    start < claims.length;
    start += SEND_CONCURRENCY
  ) {
    const chunk = claims.slice(
      start,
      start + SEND_CONCURRENCY,
    );

    const outcomes = await Promise.all(
      chunk.map(
        (claim) =>
          sendAndComplete(
            adminClient,
            serviceAccount,
            accessToken,
            claim,
          ),
      ),
    );

    for (const outcome of outcomes) {
      result.sent += outcome.sent;
      result.retrying += outcome.retrying;
      result.failed += outcome.failed;
      result.completionErrors += outcome.completionErrors;
    }
  }

  return jsonResponse({
    claimed: claims.length,
    sent: result.sent,
    retrying: result.retrying,
    failed: result.failed,
    completionErrors: result.completionErrors,
  });
});

async function sendAndComplete(
  adminClient: AppClient,
  serviceAccount: ServiceAccount,
  accessToken: string,
  claim: PushClaim,
): Promise<DispatchResult> {
  const outcome: DispatchResult = {
    sent: 0,
    retrying: 0,
    failed: 0,
    completionErrors: 0,
  };

  const controller = new AbortController();
  const timeout = setTimeout(
    () => controller.abort(),
    10_000,
  );

  try {
    const response = await fetch(
      `https://fcm.googleapis.com/v1/projects/${
        encodeURIComponent(serviceAccount.project_id)
      }/messages:send`,
      {
        method: "POST",
        headers: {
          Authorization: `Bearer ${accessToken}`,
          "Content-Type": "application/json",
        },
        body: JSON.stringify({
          message: {
            token: claim.fcm_token,
            notification: {
              title: claim.title,
              body: claim.message,
            },
            data: {
              notificationId: claim.notification_id,
              notificationType: claim.notification_type,
              dueOn: claim.due_on ?? "",
              title: claim.title,
              message: claim.message,
            },
            android: {
              priority: "NORMAL",
              notification: {
                channel_id: "medical_reminders",
                tag: `fursight_${claim.notification_id}`,
                default_sound: true,
              },
            },
          },
        }),
        signal: controller.signal,
      },
    );

    const responseBody = await readJson(response);

    if (response.ok) {
      const providerMessageId = isRecord(responseBody) &&
          typeof responseBody.name === "string"
        ? responseBody.name
        : "";

      const completed = await completeDelivery(
        adminClient,
        claim.delivery_id,
        {
          succeeded: true,
          providerMessageId,
          errorCode: null,
          retryable: false,
          disableDevice: false,
          retryAfterSeconds: null,
        },
      );

      if (completed) {
        outcome.sent = 1;
      } else {
        outcome.completionErrors = 1;
      }

      return outcome;
    }

    const errorCode = extractFcmErrorCode(
      responseBody,
      response.status,
    );

    const retryable = response.status === 429 ||
      response.status >= 500 ||
      [
        "UNAVAILABLE",
        "INTERNAL",
        "QUOTA_EXCEEDED",
      ].includes(errorCode);

    const disableDevice = [
      "UNREGISTERED",
      "SENDER_ID_MISMATCH",
    ].includes(errorCode);

    const completed = await completeDelivery(
      adminClient,
      claim.delivery_id,
      {
        succeeded: false,
        providerMessageId: null,
        errorCode,
        retryable,
        disableDevice,
        retryAfterSeconds: parseRetryAfter(
          response.headers.get(
            "Retry-After",
          ),
        ),
      },
    );

    if (!completed) {
      outcome.completionErrors = 1;
    } else if (
      retryable &&
      !disableDevice &&
      claim.delivery_attempt < 5
    ) {
      outcome.retrying = 1;
    } else {
      outcome.failed = 1;
    }

    return outcome;
  } catch (_) {
    const completed = await completeDelivery(
      adminClient,
      claim.delivery_id,
      {
        succeeded: false,
        providerMessageId: null,
        errorCode: "NETWORK_ERROR",
        retryable: true,
        disableDevice: false,
        retryAfterSeconds: null,
      },
    );

    if (completed) {
      outcome.retrying = 1;
    } else {
      outcome.completionErrors = 1;
    }

    return outcome;
  } finally {
    clearTimeout(timeout);
  }
}

async function completeDelivery(
  adminClient: AppClient,
  deliveryId: string,
  input: {
    succeeded: boolean;
    providerMessageId: string | null;
    errorCode: string | null;
    retryable: boolean;
    disableDevice: boolean;
    retryAfterSeconds: number | null;
  },
): Promise<boolean> {
  const { data, error } = await adminClient.rpc(
    "complete_push_delivery",
    {
      p_delivery_id: deliveryId,
      p_succeeded: input.succeeded,
      p_provider_message_id: input.providerMessageId,
      p_error_code: input.errorCode,
      p_retryable: input.retryable,
      p_disable_device: input.disableDevice,
      p_retry_after_seconds: input.retryAfterSeconds,
      p_completed_at: new Date().toISOString(),
    },
  );

  return !error && data === true;
}

async function createFirebaseAccessToken(
  serviceAccount: ServiceAccount,
): Promise<string> {
  const now = Math.floor(
    Date.now() / 1_000,
  );

  const tokenUri = serviceAccount.token_uri ??
    "https://oauth2.googleapis.com/token";

  const encodedHeader = base64UrlEncode(
    JSON.stringify({
      alg: "RS256",
      typ: "JWT",
    }),
  );

  const encodedClaims = base64UrlEncode(
    JSON.stringify({
      iss: serviceAccount.client_email,
      scope: OAUTH_SCOPE,
      aud: tokenUri,
      iat: now,
      exp: now + 3_600,
    }),
  );

  const signingInput = `${encodedHeader}.${encodedClaims}`;

  const privateKey = await importPrivateKey(
    serviceAccount.private_key,
  );

  const signature = await crypto.subtle.sign(
    "RSASSA-PKCS1-v1_5",
    privateKey,
    new TextEncoder().encode(
      signingInput,
    ),
  );

  const assertion = `${signingInput}.` +
    base64UrlEncodeBytes(
      new Uint8Array(signature),
    );

  const response = await fetch(
    tokenUri,
    {
      method: "POST",
      headers: {
        "Content-Type": "application/x-www-form-urlencoded",
      },
      body: new URLSearchParams({
        grant_type: "urn:ietf:params:oauth:grant-type:jwt-bearer",
        assertion,
      }),
    },
  );

  const body = await readJson(response);

  if (
    !response.ok ||
    !isRecord(body) ||
    typeof body.access_token !== "string" ||
    !body.access_token
  ) {
    throw new Error(
      "Firebase OAuth failed",
    );
  }

  return body.access_token;
}

function importPrivateKey(
  pem: string,
): Promise<CryptoKey> {
  const normalized = pem
    .replace(/\\n/g, "\n")
    .replace(
      "-----BEGIN PRIVATE KEY-----",
      "",
    )
    .replace(
      "-----END PRIVATE KEY-----",
      "",
    )
    .replace(/\s/g, "");

  const bytes = Uint8Array.from(
    atob(normalized),
    (character) => character.charCodeAt(0),
  );

  return crypto.subtle.importKey(
    "pkcs8",
    bytes,
    {
      name: "RSASSA-PKCS1-v1_5",
      hash: "SHA-256",
    },
    false,
    ["sign"],
  );
}

function parseServiceAccount(
  value: string,
): ServiceAccount | null {
  try {
    const parsed = JSON.parse(value);

    if (
      !isRecord(parsed) ||
      typeof parsed.project_id !== "string" ||
      typeof parsed.client_email !== "string" ||
      typeof parsed.private_key !== "string" ||
      !parsed.project_id ||
      !parsed.client_email ||
      !parsed.private_key
    ) {
      return null;
    }

    return {
      project_id: parsed.project_id,
      client_email: parsed.client_email,
      private_key: parsed.private_key,
      token_uri: typeof parsed.token_uri === "string"
        ? parsed.token_uri
        : undefined,
    };
  } catch (_) {
    return null;
  }
}

function toPushClaim(
  value: unknown,
): PushClaim | null {
  if (!isRecord(value)) {
    return null;
  }

  const requiredStrings = [
    "delivery_id",
    "registration_id",
    "fcm_token",
    "notification_id",
    "notification_type",
    "title",
    "message",
  ] as const;

  if (
    !requiredStrings.every(
      (key) =>
        typeof value[key] === "string" &&
        value[key].length > 0,
    ) ||
    !(value.due_on === null ||
      (typeof value.due_on === "string" && value.due_on.length > 0)) ||
    typeof value.delivery_attempt !== "number"
  ) {
    return null;
  }

  return value as PushClaim;
}

function extractFcmErrorCode(
  body: unknown,
  status: number,
): string {
  if (
    isRecord(body) &&
    isRecord(body.error)
  ) {
    const details = body.error.details;

    if (Array.isArray(details)) {
      for (const detail of details) {
        if (
          isRecord(detail) &&
          typeof detail.errorCode === "string"
        ) {
          return detail.errorCode;
        }
      }
    }

    if (
      typeof body.error.status === "string"
    ) {
      return body.error.status;
    }
  }

  return `HTTP_${status}`;
}

function parseRetryAfter(
  value: string | null,
): number | null {
  if (!value) {
    return null;
  }

  const seconds = Number.parseInt(
    value,
    10,
  );

  if (
    Number.isFinite(seconds) &&
    seconds >= 1 &&
    seconds <= 3_600
  ) {
    return seconds;
  }

  const dateMillis = Date.parse(value);

  if (Number.isNaN(dateMillis)) {
    return null;
  }

  return Math.min(
    3_600,
    Math.max(
      1,
      Math.ceil(
        (
          dateMillis -
          Date.now()
        ) / 1_000,
      ),
    ),
  );
}

function parseBatchSize(
  value: string | undefined,
): number {
  const parsed = Number.parseInt(
    value ?? "",
    10,
  );

  if (
    !Number.isFinite(parsed) ||
    parsed < 1
  ) {
    return DEFAULT_BATCH_SIZE;
  }

  return Math.min(
    parsed,
    MAX_BATCH_SIZE,
  );
}

function constantTimeEquals(
  left: string,
  right: string,
): boolean {
  const leftBytes = new TextEncoder().encode(left);

  const rightBytes = new TextEncoder().encode(right);

  if (
    leftBytes.length !==
      rightBytes.length
  ) {
    return false;
  }

  let difference = 0;

  for (
    let index = 0;
    index < leftBytes.length;
    index += 1
  ) {
    difference |= leftBytes[index] ^
      rightBytes[index];
  }

  return difference === 0;
}

function base64UrlEncode(
  value: string,
): string {
  return base64UrlEncodeBytes(
    new TextEncoder().encode(value),
  );
}

function base64UrlEncodeBytes(
  value: Uint8Array,
): string {
  let binary = "";

  for (const byte of value) {
    binary += String.fromCharCode(byte);
  }

  return btoa(binary)
    .replace(/\+/g, "-")
    .replace(/\//g, "_")
    .replace(/=+$/g, "");
}

async function readJson(
  response: Response,
): Promise<unknown> {
  try {
    return await response.json();
  } catch (_) {
    return null;
  }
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

function jsonResponse(
  body: Record<string, unknown>,
  status = 200,
): Response {
  return new Response(
    JSON.stringify(body),
    {
      status,
      headers: jsonHeaders,
    },
  );
}
