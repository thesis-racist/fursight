import type { ProviderMessage } from "./prompt.ts";

export type ProviderResult =
  | { ok: true; reply: string }
  | { ok: false; status: 429 | 502 | 504 };

type SpaceRequest = {
  apiKey: string;
  messages: ProviderMessage[];
  fetcher?: typeof fetch;
  timeoutMillis?: number;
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
          max_new_tokens: 512,
        }),
        signal: abortController.signal,
      },
    );
    if (!startResponse.ok) return providerFailure(startResponse.status);

    const startBody: unknown = await startResponse.json();
    const eventId = isRecord(startBody) ? startBody.event_id : null;
    if (typeof eventId !== "string" || !EVENT_ID_PATTERN.test(eventId)) {
      return { ok: false, status: 502 };
    }

    const resultResponse = await fetcher(
      `${SPACE_URL}/gradio_api/call/chat/${eventId}`,
      {
        method: "GET",
        headers: { Authorization: authorization },
        signal: abortController.signal,
      },
    );
    if (!resultResponse.ok) return providerFailure(resultResponse.status);

    const stream = resultResponse.body;
    if (!stream) return { ok: false, status: 502 };
    const reader = stream.pipeThrough(new TextDecoderStream()).getReader();
    let buffer = "";
    while (true) {
      const { done, value } = await reader.read();
      buffer += value ?? "";
      if (buffer.length > 131_072) return { ok: false, status: 502 };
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
    return parseEvent(buffer) ?? { ok: false, status: 502 };
  } catch (error) {
    return {
      ok: false,
      status: error instanceof DOMException && error.name === "AbortError"
        ? 504
        : 502,
    };
  } finally {
    clearTimeout(timeoutId);
  }
}

function parseEvent(event: string): ProviderResult | null {
  const lines = event.split("\n");
  const name = lines.find((line) => line.startsWith("event:"))
    ?.slice(6).trim();
  if (name === "error") return { ok: false, status: 502 };
  if (name !== "complete") return null;
  const data = lines.filter((line) => line.startsWith("data:"))
    .map((line) => line.slice(5).trimStart()).join("\n");
  try {
    const result: unknown = JSON.parse(data);
    const reply = Array.isArray(result) ? result[0] : null;
    return typeof reply === "string" && reply.trim()
      ? { ok: true, reply: reply.trim() }
      : { ok: false, status: 502 };
  } catch (_) {
    return { ok: false, status: 502 };
  }
}

function providerFailure(status: number): ProviderResult {
  return { ok: false, status: status === 429 ? 429 : 502 };
}

function isRecord(value: unknown): value is Record<string, unknown> {
  return typeof value === "object" && value !== null && !Array.isArray(value);
}
