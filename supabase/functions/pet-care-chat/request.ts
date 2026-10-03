export type ChatRequest = {
  userMessage: string;
  selectedPetIds: string[];
  conversationId: string | null;
  persistHistory: boolean;
  requestId: string | null;
};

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

  const userMessage = typeof input.userMessage === "string"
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
