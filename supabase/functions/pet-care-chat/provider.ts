export type ProviderRequest = {
  baseUrl: string;
  apiKey: string;
  payload: Record<string, unknown>;
  timeoutMillis?: number;
  fetcher?: typeof fetch;
};

export type ProviderResult =
  | {
    ok: true;
    reply: string;
  }
  | {
    ok: false;
    status: 502 | 504;
  };

const DEFAULT_TIMEOUT_MILLIS = 15_000;

export async function requestProviderCompletion(
  request: ProviderRequest,
): Promise<ProviderResult> {
  const abortController = new AbortController();
  const timeoutId = setTimeout(
    () => abortController.abort(),
    request.timeoutMillis ??
      DEFAULT_TIMEOUT_MILLIS,
  );

  try {
    const providerResponse = await (
      request.fetcher ?? fetch
    )(
      buildProviderUrl(request.baseUrl),
      {
        method: "POST",
        headers: {
          "Content-Type": "application/json",
          "api-key": request.apiKey,
        },
        body: JSON.stringify(request.payload),
        signal: abortController.signal,
      },
    );

    if (!providerResponse.ok) {
      return {
        ok: false,
        status: 502,
      };
    }

    const providerBody = await providerResponse.json();

    const reply = providerBody?.choices?.[0]?.message?.content;

    if (
      typeof reply !== "string" ||
      !reply.trim()
    ) {
      return {
        ok: false,
        status: 502,
      };
    }

    return {
      ok: true,
      reply: reply.trim(),
    };
  } catch (error) {
    return {
      ok: false,
      status: isAbortError(error) ? 504 : 502,
    };
  } finally {
    clearTimeout(timeoutId);
  }
}

function buildProviderUrl(
  baseUrl: string,
): string {
  return (
    `${baseUrl.replace(/\/+$/, "")}` +
    "/chat/completions" +
    "?api-version=2024-05-01-preview"
  );
}

function isAbortError(error: unknown): boolean {
  return (
    error instanceof DOMException &&
    error.name === "AbortError"
  );
}
