import type { ProviderMessage } from "./prompt.ts";

export type ProviderFailure = {
  ok: false;
  status: 429 | 502 | 504;
  phase: "submit" | "queue";
  reason:
    | "http"
    | "response"
    | "generation"
    | "transport"
    | "timeout"
    | "quota"
    | "capacity";
  upstreamStatus?: number;
  retryable: boolean;
};

export type ProviderGeneration = {
  model: string;
  revision?: string;
  inferenceMillis: number;
  inputTokens: number;
  outputTokens: number;
};
export type ProviderResult = {
  ok: true;
  reply: string;
  generation?: ProviderGeneration;
} | ProviderFailure;

type SpaceRequest = {
  apiKey: string;
  messages: ProviderMessage[];
  fetcher?: typeof fetch;
  timeoutMillis?: number;
  maxNewTokens?: number;
};

const SPACE_URL = "https://kisho00-base-model.hf.space";
const DEFAULT_TIMEOUT_MILLIS = 110_000;
const EVENT_ID_PATTERN = /^[A-Za-z0-9_-]+$/;

export async function requestSpaceCompletion(
  request: SpaceRequest,
): Promise<ProviderResult> {
  const abortController = new AbortController();
  const timeoutId = setTimeout(
    () => abortController.abort(),
    request.timeoutMillis ?? DEFAULT_TIMEOUT_MILLIS,
  );
  const fetcher = request.fetcher ?? fetch;
  const authorization = `Bearer ${request.apiKey}`;
  let phase: ProviderFailure["phase"] = "submit";

  try {
    const startResponse = await fetcher(
      `${SPACE_URL}/gradio_api/call/v2/chat`,
      {
        method: "POST",
        headers: {
          "Content-Type": "application/json",
          Authorization: authorization,
        },
        body: JSON.stringify({
          messages_json: JSON.stringify(request.messages),
          max_new_tokens: request.maxNewTokens ?? 360,
        }),
        signal: abortController.signal,
      },
    );
    if (!startResponse.ok) return httpFailure(startResponse.status, phase);

    const startBody: unknown = await startResponse.json().catch(() => null);
    const eventId = isRecord(startBody) ? startBody.event_id : null;
    if (typeof eventId !== "string" || !EVENT_ID_PATTERN.test(eventId)) {
      return failure(phase, "response", 502);
    }

    phase = "queue";
    const resultResponse = await fetcher(
      `${SPACE_URL}/gradio_api/call/chat/${eventId}`,
      {
        method: "GET",
        headers: { Authorization: authorization },
        signal: abortController.signal,
      },
    );
    if (!resultResponse.ok) return httpFailure(resultResponse.status, phase);

    const stream = resultResponse.body;
    if (!stream) return failure(phase, "response", 502);
    const reader = stream.pipeThrough(new TextDecoderStream()).getReader();
    let buffer = "";
    try {
      while (true) {
        const { done, value } = await reader.read();
        buffer += value ?? "";
        if (buffer.length > 131_072) return failure(phase, "response", 502);
        const normalized = buffer.replaceAll("\r\n", "\n");
        const end = normalized.lastIndexOf("\n\n");
        if (end >= 0) {
          const events = normalized.slice(0, end).split("\n\n");
          buffer = normalized.slice(end + 2);
          for (const event of events) {
            const parsed = parseEvent(event);
            if (parsed) return parsed;
          }
        }
        if (done) break;
      }
      return parseEvent(buffer) ?? failure(phase, "response", 502);
    } finally {
      void reader.cancel().catch(() => {});
    }
  } catch {
    return abortController.signal.aborted
      ? failure(phase, "timeout", 504)
      : failure(phase, "transport", 502);
  } finally {
    clearTimeout(timeoutId);
  }
}

function parseEvent(event: string): ProviderResult | null {
  const lines = event.split("\n");
  const name = lines.find((line) => line.startsWith("event:"))
    ?.slice(6).trim();
  const data = lines.filter((line) => line.startsWith("data:"))
    .map((line) => line.slice(5).trimStart()).join("\n");
  if (name === "error") return generationFailure(data);
  if (name !== "complete") return null;
  try {
    const result: unknown = JSON.parse(data);
    const reply = Array.isArray(result) ? result[0] : null;
    if (isRecord(reply) && reply.schema === "fursight.generation.v1") {
      if (
        typeof reply.reply !== "string" || !reply.reply.trim() ||
        typeof reply.model !== "string" ||
        !/^[\w.-]+\/[\w.-]+$/.test(reply.model) ||
        ![reply.inferenceMillis, reply.inputTokens, reply.outputTokens].every((
          value,
        ) => typeof value === "number" && Number.isFinite(value) && value >= 0)
      ) return failure("queue", "response", 502);
      return {
        ok: true,
        reply: reply.reply.trim(),
        generation: {
          model: reply.model,
          ...(typeof reply.modelRevision === "string"
            ? { revision: reply.modelRevision }
            : {}),
          inferenceMillis: reply.inferenceMillis as number,
          inputTokens: reply.inputTokens as number,
          outputTokens: reply.outputTokens as number,
        },
      };
    }
    return typeof reply === "string" && reply.trim()
      ? { ok: true, reply: reply.trim() }
      : failure("queue", "response", 502);
  } catch (_) {
    return failure("queue", "response", 502);
  }
}

function generationFailure(data: string): ProviderFailure {
  // Only classify known service errors. Never return or log upstream exception text.
  try {
    const error: unknown = JSON.parse(data);
    if (isRecord(error)) {
      const title = typeof error.title === "string" ? error.title : "";
      const message = typeof error.error === "string" ? error.error : "";
      if (
        title === "ZeroGPU quota exceeded" ||
        /(?:exceeded your (?:ZeroGPU runs limit|GPU quota)|Space app has reached its GPU limit)/i
          .test(message)
      ) return failure("queue", "quota", 429);
      if (title === "ZeroGPU pending credits exceeded") {
        return failure("queue", "capacity", 429);
      }
    }
  } catch {
    // Unrecognized errors retain the generic generation-failure category.
  }
  return failure("queue", "generation", 502);
}

function httpFailure(
  upstreamStatus: number,
  phase: ProviderFailure["phase"],
): ProviderFailure {
  const status = upstreamStatus === 429
    ? 429
    : upstreamStatus === 504
    ? 504
    : 502;
  return {
    ...failure(phase, "http", status),
    upstreamStatus,
    // Once a job is accepted, resubmitting can duplicate GPU work. Authentication
    // and rate-limit errors are also not resolved by an immediate retry.
    retryable: phase === "submit" && [502, 503, 504].includes(upstreamStatus),
  };
}

function failure(
  phase: ProviderFailure["phase"],
  reason: ProviderFailure["reason"],
  status: ProviderFailure["status"],
): ProviderFailure {
  return { ok: false, status, phase, reason, retryable: false };
}

function isRecord(value: unknown): value is Record<string, unknown> {
  return typeof value === "object" && value !== null && !Array.isArray(value);
}
