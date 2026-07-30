import {
  requestProviderCompletion,
} from "./provider.ts"

Deno.test("returns a trimmed provider reply", async () => {
  let requestedUrl = ""

  const result = await requestProviderCompletion({
    baseUrl: "https://provider.example/",
    apiKey: "test-key",
    payload: {
      model: "test-model",
      messages: [],
    },
    fetcher: (input) => {
      requestedUrl = String(input)

      return Promise.resolve(
        Response.json({
          choices: [
            {
              message: {
                content: " Advice ",
              },
            },
          ],
        }),
      )
    },
  })

  assert(result.ok)
  assertEquals(result.reply, "Advice")
  assertEquals(
    requestedUrl,
    "https://provider.example/chat/completions" +
      "?api-version=2024-05-01-preview",
  )
})

Deno.test("returns 502 for an invalid provider response", async () => {
  const result = await requestProviderCompletion({
    baseUrl: "https://provider.example",
    apiKey: "test-key",
    payload: {},
    fetcher: () =>
      Promise.resolve(Response.json({})),
  })

  assert(!result.ok)
  assertEquals(result.status, 502)
})

Deno.test("returns 504 when the provider times out", async () => {
  const result = await requestProviderCompletion({
    baseUrl: "https://provider.example",
    apiKey: "test-key",
    payload: {},
    timeoutMillis: 1,
    fetcher: (_input, init) =>
      new Promise<Response>((_resolve, reject) => {
        init?.signal?.addEventListener(
          "abort",
          () => {
            reject(
              new DOMException(
                "Aborted",
                "AbortError",
              ),
            )
          },
          { once: true },
        )
      }),
  })

  assert(!result.ok)
  assertEquals(result.status, 504)
})

function assert(
  condition: unknown,
  message = "Assertion failed",
): asserts condition {
  if (!condition) {
    throw new Error(message)
  }
}

function assertEquals(
  actual: unknown,
  expected: unknown,
): void {
  if (actual !== expected) {
    throw new Error(
      `Expected ${String(expected)}, received ${String(actual)}`,
    )
  }
}
