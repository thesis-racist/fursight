import assert from "node:assert/strict";
import { test } from "node:test";
import { requestSpaceCompletion } from "./provider.ts";

const messages = [{ role: "user" as const, content: "How is my pet?" }];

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
  assert.equal(JSON.parse(calls[0].body ?? "{}").max_new_tokens, 512);
});

test("Space rate limit is surfaced without exposing provider response", async () => {
  const result = await requestSpaceCompletion({
    apiKey: "test-token",
    messages,
    fetcher: () =>
      Promise.resolve(new Response("quota details", { status: 429 })),
  });
  assert.deepEqual(result, { ok: false, status: 429 });
});
