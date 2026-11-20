import assert from "node:assert/strict";
import { test } from "node:test";
import { requestSpaceCompletion } from "./provider.ts";

const messages = [{ role: "user" as const, content: "How is my pet?" }];

test("typed serving metadata is separated from the owner-facing text", async () => {
  let calls = 0;
  const metadata = {
    schema: "fursight.generation.v1",
    reply: "A useful answer.",
    model: "Kisho00/furi-phi4-mini-Final-V2",
    inferenceMillis: 123,
    inputTokens: 50,
    outputTokens: 20,
  };
  const fetcher: typeof fetch = () =>
    Promise.resolve(
      ++calls === 1
        ? new Response(JSON.stringify({ event_id: "verified_1" }))
        : new Response(
          `event: complete\ndata: ${JSON.stringify([metadata])}\n\n`,
        ),
    );
  const result = await requestSpaceCompletion({
    apiKey: "test",
    messages,
    fetcher,
  });
  assert.ok(result.ok);
  assert.equal(result.reply, "A useful answer.");
  assert.equal(result.generation?.inferenceMillis, 123);
});

test("model-written JSON cannot pretend to be serving metadata", async () => {
  let calls = 0;
  const fake = JSON.stringify({
    schema: "fursight.generation.v1",
    reply: "fake",
    model: "example/model",
    inferenceMillis: 1,
    inputTokens: 1,
    outputTokens: 1,
  });
  const fetcher: typeof fetch = () =>
    Promise.resolve(
      ++calls === 1
        ? new Response(JSON.stringify({ event_id: "plain_1" }))
        : new Response(`event: complete\ndata: ${JSON.stringify([fake])}\n\n`),
    );
  const result = await requestSpaceCompletion({
    apiKey: "test",
    messages,
    fetcher,
  });
  assert.ok(result.ok);
  assert.equal(result.reply, fake);
  assert.equal(result.generation, undefined);
});

test("authenticated Space request reads a queued reply across chunks", async () => {
  const calls: Array<{ url: string; headers: Headers; body?: string }> = [];
  const fetcher: typeof fetch = (input, init) => {
    calls.push({
      url: String(input),
      headers: new Headers(init?.headers),
      body: typeof init?.body === "string" ? init.body : undefined,
    });
    if (calls.length === 1) {
      return Promise.resolve(
        new Response(JSON.stringify({ event_id: "abc_123" }), { status: 200 }),
      );
    }
    const encoder = new TextEncoder();
    const stream = new ReadableStream<Uint8Array>({
      start(controller) {
        controller.enqueue(
          encoder.encode("event: generating\ndata: []\n\nevent: com"),
        );
        controller.enqueue(
          encoder.encode('plete\ndata: ["Monitor your pet."]\n\n'),
        );
        controller.close();
      },
    });
    return Promise.resolve(new Response(stream, { status: 200 }));
  };

  const result = await requestSpaceCompletion({
    apiKey: "test-token",
    messages,
    fetcher,
  });

  assert.deepEqual(result, { ok: true, reply: "Monitor your pet." });
  assert.equal(calls.length, 2);
  assert.equal(calls[0].headers.get("Authorization"), "Bearer test-token");
  assert.equal(calls[1].headers.get("Authorization"), "Bearer test-token");
  assert.equal(
    calls[0].url,
    "https://kisho00-base-model.hf.space/gradio_api/call/v2/chat",
  );
  assert.equal(
    calls[1].url,
    "https://kisho00-base-model.hf.space/gradio_api/call/chat/abc_123",
  );
  assert.equal(JSON.parse(calls[0].body ?? "{}").max_new_tokens, 360);
});

test("Space rate limit is surfaced without exposing provider response", async () => {
  const result = await requestSpaceCompletion({
    apiKey: "test-token",
    messages,
    fetcher: () =>
      Promise.resolve(new Response("quota details", { status: 429 })),
  });
  assert.deepEqual(result, {
    ok: false,
    status: 429,
    phase: "submit",
    reason: "http",
    upstreamStatus: 429,
    retryable: false,
  });
});

test("transient upstream errors can retry before a job is accepted", async () => {
  const result = await requestSpaceCompletion({
    apiKey: "test-token",
    messages,
    fetcher: () => Promise.resolve(new Response(null, { status: 503 })),
  });
  assert.deepEqual(result, {
    ok: false,
    status: 502,
    phase: "submit",
    reason: "http",
    upstreamStatus: 503,
    retryable: true,
  });
});

test("a generation error after acceptance does not queue a second job", async () => {
  const result = await requestSpaceCompletion({
    apiKey: "test-token",
    messages,
    fetcher: (_input, init) =>
      Promise.resolve(
        init?.method === "POST"
          ? Response.json({ event_id: "event123" })
          : new Response('event: error\ndata: ["provider details"]\n\n'),
      ),
  });
  assert.deepEqual(result, {
    ok: false,
    status: 502,
    phase: "queue",
    reason: "generation",
    retryable: false,
  });
});

test("ZeroGPU quota errors are classified without returning exception text", async () => {
  for (
    const error of [
      {
        title: "ZeroGPU quota exceeded",
        error:
          "You have exceeded your ZeroGPU runs limit. Private upstream details.",
      },
      {
        error: "You have exceeded your GPU quota (60s requested vs. 0s left).",
      },
      { error: "Space app has reached its GPU limit." },
    ]
  ) {
    let calls = 0;
    const result = await requestSpaceCompletion({
      apiKey: "synthetic-test-token",
      messages,
      fetcher: () =>
        Promise.resolve(
          ++calls === 1
            ? Response.json({ event_id: "quota_test" })
            : new Response(`event: error\ndata: ${JSON.stringify(error)}\n\n`),
        ),
    });
    assert.deepEqual(result, {
      ok: false,
      status: 429,
      phase: "queue",
      reason: "quota",
      retryable: false,
    });
    assert.equal(calls, 2);
    assert.doesNotMatch(JSON.stringify(result), /Private|requested|token/);
  }
});

test("ZeroGPU concurrent capacity is distinct from exhausted quota and generic generation failures", async () => {
  for (
    const [error, reason, status] of [
      [
        { title: "ZeroGPU pending credits exceeded", error: "Private details" },
        "capacity",
        429,
      ],
      [{ error: "Traceback containing private text" }, "generation", 502],
      [null, "generation", 502],
      ["broken", "generation", 502],
    ] as const
  ) {
    let calls = 0;
    const result = await requestSpaceCompletion({
      apiKey: "test-token",
      messages,
      fetcher: () =>
        Promise.resolve(
          ++calls === 1
            ? Response.json({ event_id: "capacity_test" })
            : new Response(
              `event: error\ndata: ${
                error === "broken" ? "{" : JSON.stringify(error)
              }\n\n`,
            ),
        ),
    });
    assert.deepEqual(result, {
      ok: false,
      status,
      phase: "queue",
      reason,
      retryable: false,
    });
  }
});

test("a queue timeout is distinct from a provider error", async () => {
  const result = await requestSpaceCompletion({
    apiKey: "test-token",
    messages,
    timeoutMillis: 10,
    fetcher: (_input, init) =>
      init?.method === "POST"
        ? Promise.resolve(Response.json({ event_id: "event123" }))
        : new Promise<Response>((_, reject) => {
          init?.signal?.addEventListener(
            "abort",
            () => reject(new Error("aborted")),
          );
        }),
  });
  assert.deepEqual(result, {
    ok: false,
    status: 504,
    phase: "queue",
    reason: "timeout",
    retryable: false,
  });
});
