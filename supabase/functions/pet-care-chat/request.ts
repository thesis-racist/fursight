export type ChatRequest = {
  userMessage: string;
  selectedPetIds: string[];
  conversationId: string | null;
  persistHistory: boolean;
  requestId: string | null;
  /** The owner's local date (YYYY-MM-DD), so "today" matches the phone. */
  today: string;
};

const DATE_PATTERN = /^\d{4}-\d{2}-\d{2}$/;

/**
 * The phone's local date when it is a real date within a day of UTC (every time zone is),
 * otherwise the UTC date. Health states then count the owner's "today" the same way the app
 * does instead of losing this morning's logs before 08:00 in UTC+8.
 */
export function resolveLocalDate(raw: unknown, now: Date = new Date()): string {
  const utc = now.toISOString().slice(0, 10);
  if (typeof raw !== "string" || !DATE_PATTERN.test(raw)) return utc;
  const parsed = new Date(`${raw}T00:00:00Z`);
  if (
    Number.isNaN(parsed.getTime()) ||
    parsed.toISOString().slice(0, 10) !== raw
  ) return utc;
  const dayMs = 24 * 60 * 60 * 1000;
  const utcMidnight = new Date(`${utc}T00:00:00Z`).getTime();
  return Math.abs(parsed.getTime() - utcMidnight) <= dayMs ? raw : utc;
}

export type ChatRequestResult =
  | {
    ok: true;
    value: ChatRequest;
  }
  | {
    ok: false;
    error: string;
    status: number;
  };

export const MAX_REQUEST_BODY_BYTES = 16 * 1024;
export const MAX_MESSAGE_LENGTH = 4_000;
export const MAX_PETS = 20;

const UUID_PATTERN =
  /^[0-9a-f]{8}-[0-9a-f]{4}-[1-5][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$/i;
const INVALID_VALUE = Symbol("invalid-value");

export function isJsonContentType(
  request: Request,
): boolean {
  const contentType = request.headers.get("Content-Type") ?? "";

  return contentType
    .toLowerCase()
    .startsWith("application/json");
}

export async function readChatRequest(
  request: Request,
  isAssessment = false,
): Promise<ChatRequestResult> {
  const declaredLength = readDeclaredContentLength(request);

  if (
    declaredLength !== null &&
    declaredLength > MAX_REQUEST_BODY_BYTES
  ) {
    return failure(
      "Request body is too large",
      413,
    );
  }

  const textResult = await readBoundedBody(request);

  if (!textResult.ok) {
    return textResult;
  }

  let input: unknown;

  try {
    input = JSON.parse(textResult.value);
  } catch (_) {
    return failure("Invalid JSON body", 400);
  }

  if (!isRecord(input)) {
    return failure("Invalid request body", 400);
  }

  const userMessage = isAssessment
    ? "Assess this pet's current care needs."
    : typeof input.userMessage === "string"
    ? input.userMessage.trim()
    : "";

  if (
    !userMessage ||
    userMessage.length > MAX_MESSAGE_LENGTH
  ) {
    return failure("Invalid user message", 400);
  }

  const selectedPetIdsResult = readSelectedPetIds(input);

  if (!selectedPetIdsResult.ok) {
    return failure(
      selectedPetIdsResult.error,
      400,
    );
  }

  if (
    input.persistHistory !== undefined &&
    typeof input.persistHistory !== "boolean"
  ) {
    return failure(
      "Invalid history preference",
      400,
    );
  }

  const conversationId = readOptionalUuid(
    input.conversationId,
  );

  if (conversationId === INVALID_VALUE) {
    return failure(
      "Invalid conversation identifier",
      400,
    );
  }

  const requestId = readOptionalUuid(
    input.requestId,
  );

  if (requestId === INVALID_VALUE) {
    return failure(
      "Invalid request identifier",
      400,
    );
  }

  if (
    isAssessment &&
    (selectedPetIdsResult.value.length !== 1 ||
      input.persistHistory === true || conversationId !== null ||
      requestId !== null)
  ) {
    return failure("An assessment requires one pet and no chat history", 400);
  }

  const persistHistory = input.persistHistory === true ||
    conversationId !== null;

  if (persistHistory && requestId === null) {
    return failure(
      "A request identifier is required for durable history",
      400,
    );
  }

  return {
    ok: true,
    value: {
      userMessage,
      selectedPetIds: selectedPetIdsResult.value,
      conversationId,
      persistHistory,
      requestId,
      today: resolveLocalDate(input.localDate),
    },
  };
}

async function readBoundedBody(
  request: Request,
): Promise<
  | {
    ok: true;
    value: string;
  }
  | {
    ok: false;
    error: string;
    status: number;
  }
> {
  if (!request.body) {
    return failure("Invalid JSON body", 400);
  }

  const reader = request.body.getReader();
  const chunks: Uint8Array[] = [];
  let totalBytes = 0;

  try {
    while (true) {
      const { done, value } = await reader.read();

      if (done) {
        break;
      }

      if (!value) {
        continue;
      }

      totalBytes += value.byteLength;

      if (totalBytes > MAX_REQUEST_BODY_BYTES) {
        await reader.cancel();
        return failure(
          "Request body is too large",
          413,
        );
      }

      chunks.push(value);
    }
  } finally {
    reader.releaseLock();
  }

  const bodyBytes = new Uint8Array(totalBytes);
  let offset = 0;

  for (const chunk of chunks) {
    bodyBytes.set(chunk, offset);
    offset += chunk.byteLength;
  }

  return {
    ok: true,
    value: new TextDecoder().decode(bodyBytes),
  };
}

function readDeclaredContentLength(
  request: Request,
): number | null {
  const rawValue = request.headers.get("Content-Length");

  if (rawValue === null) {
    return null;
  }

  const parsedValue = Number(rawValue);

  return (
      Number.isSafeInteger(parsedValue) &&
      parsedValue >= 0
    )
    ? parsedValue
    : null;
}

function readSelectedPetIds(
  input: Record<string, unknown>,
):
  | {
    ok: true;
    value: string[];
  }
  | {
    ok: false;
    error: string;
  } {
  if (input.selectedPetIds === undefined) {
    return {
      ok: true,
      value: [],
    };
  }

  if (!Array.isArray(input.selectedPetIds)) {
    return {
      ok: false,
      error: "Invalid pet context",
    };
  }

  const rawIds = input.selectedPetIds;

  if (
    rawIds.length > MAX_PETS ||
    !rawIds.every(
      (value) =>
        typeof value === "string" &&
        isUuid(value),
    )
  ) {
    return {
      ok: false,
      error: "Invalid pet context",
    };
  }

  return {
    ok: true,
    value: [...new Set(rawIds as string[])],
  };
}

function readOptionalUuid(
  value: unknown,
): string | null | typeof INVALID_VALUE {
  if (value === undefined || value === null) {
    return null;
  }

  return (
      typeof value === "string" &&
      isUuid(value)
    )
    ? value
    : INVALID_VALUE;
}

function isUuid(value: string): boolean {
  return UUID_PATTERN.test(value);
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

function failure(
  error: string,
  status: number,
): {
  ok: false;
  error: string;
  status: number;
} {
  return {
    ok: false,
    error,
    status,
  };
}
