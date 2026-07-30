import {
  isJsonContentType,
  MAX_REQUEST_BODY_BYTES,
  readChatRequest,
} from "./request.ts"

const PET_ID = "11111111-1111-4111-8111-111111111111"
const CONVERSATION_ID =
  "22222222-2222-4222-8222-222222222222"
const REQUEST_ID =
  "33333333-3333-4333-8333-333333333333"

Deno.test("recognizes JSON content types", () => {
  const jsonRequest = new Request(
    "https://example.test",
    {
      headers: {
        "Content-Type":
          "application/json; charset=utf-8",
      },
    },
  )

  const textRequest = new Request(
    "https://example.test",
    {
      headers: {
        "Content-Type": "text/plain",
      },
    },
  )

  assert(isJsonContentType(jsonRequest))
  assert(!isJsonContentType(textRequest))
})

Deno.test("reads a valid stateless request", async () => {
  const result = await readJsonRequest({
    userMessage: " General advice ",
    selectedPetIds: [PET_ID, PET_ID],
    persistHistory: false,
  })

  assert(result.ok)
  assertEquals(result.value.userMessage, "General advice")
  assertEquals(result.value.selectedPetIds, [PET_ID])
  assertEquals(result.value.persistHistory, false)
  assertEquals(result.value.conversationId, null)
  assertEquals(result.value.requestId, null)
})

Deno.test("reads a valid durable request", async () => {
  const result = await readJsonRequest({
    userMessage: "Continue",
    selectedPetIds: [PET_ID],
    conversationId: CONVERSATION_ID,
    requestId: REQUEST_ID,
    persistHistory: true,
  })

  assert(result.ok)
  assertEquals(
    result.value.conversationId,
    CONVERSATION_ID,
  )
  assertEquals(result.value.requestId, REQUEST_ID)
  assertEquals(result.value.persistHistory, true)
})

Deno.test("rejects malformed JSON", async () => {
  const result = await readChatRequest(
    new Request("https://example.test", {
      method: "POST",
      body: "{",
    }),
  )

  assertFailure(result, 400, "Invalid JSON body")
})

Deno.test("rejects an oversized streamed body", async () => {
  const body = "x".repeat(
    MAX_REQUEST_BODY_BYTES + 1,
  )

  const result = await readChatRequest(
    new Request("https://example.test", {
      method: "POST",
      body,
    }),
  )

  assertFailure(
    result,
    413,
    "Request body is too large",
  )
})

Deno.test("rejects an oversized declared body", async () => {
  const result = await readChatRequest(
    new Request("https://example.test", {
      method: "POST",
      headers: {
        "Content-Length": String(
          MAX_REQUEST_BODY_BYTES + 1,
        ),
      },
      body: "{}",
    }),
  )

  assertFailure(
    result,
    413,
    "Request body is too large",
  )
})

Deno.test("rejects a blank user message", async () => {
  const result = await readJsonRequest({
    userMessage: "   ",
  })

  assertFailure(result, 400, "Invalid user message")
})

Deno.test("rejects a message over one thousand characters", async () => {
  const result = await readJsonRequest({
    userMessage: "a".repeat(1_001),
  })

  assertFailure(result, 400, "Invalid user message")
})

Deno.test("rejects an invalid selected pet identifier", async () => {
  const result = await readJsonRequest({
    userMessage: "Help",
    selectedPetIds: ["not-a-uuid"],
  })

  assertFailure(result, 400, "Invalid pet context")
})

Deno.test("rejects more than twenty selected pets", async () => {
  const selectedPetIds = Array.from(
    { length: 21 },
    (_, index) =>
      `${String(index).padStart(8, "0")}-1111-4111-8111-111111111111`,
  )

  const result = await readJsonRequest({
    userMessage: "Help",
    selectedPetIds,
  })

  assertFailure(result, 400, "Invalid pet context")
})

Deno.test("rejects an invalid conversation identifier", async () => {
  const result = await readJsonRequest({
    userMessage: "Help",
    conversationId: "invalid",
    requestId: REQUEST_ID,
  })

  assertFailure(
    result,
    400,
    "Invalid conversation identifier",
  )
})

Deno.test("rejects an invalid request identifier", async () => {
  const result = await readJsonRequest({
    userMessage: "Help",
    persistHistory: true,
    requestId: "invalid",
  })

  assertFailure(
    result,
    400,
    "Invalid request identifier",
  )
})

Deno.test("requires a request identifier for durable history", async () => {
  const result = await readJsonRequest({
    userMessage: "Help",
    persistHistory: true,
  })

  assertFailure(
    result,
    400,
    "A request identifier is required for durable history",
  )
})

async function readJsonRequest(
  body: Record<string, unknown>,
) {
  return await readChatRequest(
    new Request("https://example.test", {
      method: "POST",
      body: JSON.stringify(body),
    }),
  )
}

function assertFailure(
  result: Awaited<ReturnType<typeof readChatRequest>>,
  expectedStatus: number,
  expectedError: string,
): void {
  assert(!result.ok)
  assertEquals(result.status, expectedStatus)
  assertEquals(result.error, expectedError)
}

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
  const actualJson = JSON.stringify(actual)
  const expectedJson = JSON.stringify(expected)

  if (actualJson !== expectedJson) {
    throw new Error(
      `Expected ${expectedJson}, received ${actualJson}`,
    )
  }
}
