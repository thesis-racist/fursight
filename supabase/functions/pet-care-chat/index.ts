import { createClient } from "@supabase/supabase-js"

type PetInput = {
  id: string
  species: "DOG" | "CAT"
  name: string
  breed: string
  sex: string
  birthDateMillis: number
  weightKg: number | null
  vaccinated: boolean
}

type LogInput = {
  id: string
  petId: string
  date: string
  type: string
  note: string
  createdAtMillis: number
}

type ChatRequest = {
  userMessage: string
  selectedPets: PetInput[]
  relatedLogs: LogInput[]
}

const corsHeaders = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers":
    "authorization, x-client-info, apikey, content-type",
  "Access-Control-Allow-Methods": "POST, OPTIONS",
}

const jsonHeaders = {
  ...corsHeaders,
  "Content-Type": "application/json",
}

const MAX_MESSAGE_LENGTH = 1_000
const MAX_PETS = 20
const MAX_LOGS = 12
const DEFAULT_REQUESTS_PER_HOUR = 20

Deno.serve(async (request) => {
  if (request.method === "OPTIONS") {
    return new Response("ok", { headers: corsHeaders })
  }

  if (request.method !== "POST") {
    return jsonResponse(
      { error: "Method not allowed" },
      405,
    )
  }

  const authorization = request.headers.get("Authorization")
  if (!authorization) {
    return jsonResponse(
      { error: "Unauthorized" },
      401,
    )
  }

  const supabaseUrl = Deno.env.get("SUPABASE_URL") ?? ""
  const anonKey = Deno.env.get("SUPABASE_ANON_KEY") ?? ""
  const serviceRoleKey =
    Deno.env.get("SUPABASE_SERVICE_ROLE_KEY") ?? ""

  if (!supabaseUrl || !anonKey || !serviceRoleKey) {
    return jsonResponse(
      { error: "Service unavailable" },
      503,
    )
  }

  const userClient = createClient(
    supabaseUrl,
    anonKey,
    {
      global: {
        headers: {
          Authorization: authorization,
        },
      },
      auth: {
        autoRefreshToken: false,
        persistSession: false,
      },
    },
  )

  const {
    data: { user },
    error: userError,
  } = await userClient.auth.getUser()

  if (userError || !user) {
    return jsonResponse(
      { error: "Unauthorized" },
      401,
    )
  }

  const body = await readRequest(request)
  if (!body.ok) {
    return jsonResponse(
      { error: body.error },
      400,
    )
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
  )

  const requestLimit = parsePositiveInteger(
    Deno.env.get("PHI_REQUESTS_PER_HOUR"),
    DEFAULT_REQUESTS_PER_HOUR,
  )

  const { data: allowed, error: quotaError } =
    await adminClient.rpc(
      "consume_ai_quota",
      {
        p_user_id: user.id,
        p_limit: requestLimit,
      },
    )

  if (quotaError) {
    return jsonResponse(
      { error: "Service unavailable" },
      503,
    )
  }

  if (allowed !== true) {
    return jsonResponse(
      { error: "Rate limit exceeded" },
      429,
    )
  }

  const apiKey = Deno.env.get("PHI_API_KEY") ?? ""
  const baseUrl = Deno.env.get("PHI_BASE_URL") ?? ""
  const model =
    Deno.env.get("PHI_MODEL") ?? "Phi-4-mini-instruct"

  if (!apiKey || !baseUrl) {
    return jsonResponse(
      { error: "Service unavailable" },
      503,
    )
  }

  const providerPayload = {
    model,
    messages: [
      {
        role: "system",
        content: SYSTEM_PROMPT,
      },
      {
        role: "user",
        content: buildPrompt(body.value),
      },
    ],
    temperature: 0.4,
    max_tokens: 500,
  }

  try {
    const providerResponse = await fetch(
      buildProviderUrl(baseUrl),
      {
        method: "POST",
        headers: {
          "Content-Type": "application/json",
          "api-key": apiKey,
        },
        body: JSON.stringify(providerPayload),
      },
    )

    if (!providerResponse.ok) {
      return jsonResponse(
        { error: "AI service unavailable" },
        502,
      )
    }

    const providerBody = await providerResponse.json()
    const reply = providerBody?.choices?.[0]?.message?.content

    if (typeof reply !== "string" || !reply.trim()) {
      return jsonResponse(
        { error: "AI service unavailable" },
        502,
      )
    }

    return jsonResponse({ reply: reply.trim() })
  } catch (_) {
    return jsonResponse(
      { error: "AI service unavailable" },
      502,
    )
  }
})

const SYSTEM_PROMPT = `
You are a pet-care assistant for cats and dogs.

Your role:
- Give only general, safety-focused pet-care guidance.
- Use the provided pet profiles and recent logs as context.
- If multiple pets are selected, distinguish broadly applicable advice from pet-specific advice.
- Keep the answer clear, practical, and friendly.

Safety rules:
- Do not diagnose diseases.
- Do not confirm that a pet has a specific illness.
- Do not provide medication dosages.
- Do not prescribe treatment.
- Do not recommend human medicine.
- If symptoms seem severe, urgent, unusual, or persistent, advise consulting a veterinarian.
`.trim()

async function readRequest(
  request: Request,
): Promise<
  | { ok: true; value: ChatRequest }
  | { ok: false; error: string }
> {
  let input: unknown

  try {
    input = await request.json()
  } catch (_) {
    return {
      ok: false,
      error: "Invalid JSON body",
    }
  }

  if (!isRecord(input)) {
    return {
      ok: false,
      error: "Invalid request body",
    }
  }

  const userMessage =
    typeof input.userMessage === "string"
      ? input.userMessage.trim()
      : ""

  if (
    !userMessage ||
    userMessage.length > MAX_MESSAGE_LENGTH
  ) {
    return {
      ok: false,
      error: "Invalid user message",
    }
  }

  if (
    !Array.isArray(input.selectedPets) ||
    input.selectedPets.length > MAX_PETS ||
    !input.selectedPets.every(isPetInput)
  ) {
    return {
      ok: false,
      error: "Invalid pet context",
    }
  }

  if (
    !Array.isArray(input.relatedLogs) ||
    input.relatedLogs.length > MAX_LOGS ||
    !input.relatedLogs.every(isLogInput)
  ) {
    return {
      ok: false,
      error: "Invalid log context",
    }
  }

  return {
    ok: true,
    value: {
      userMessage,
      selectedPets: input.selectedPets,
      relatedLogs: input.relatedLogs,
    },
  }
}

function isPetInput(value: unknown): value is PetInput {
  if (!isRecord(value)) {
    return false
  }

  return (
    typeof value.id === "string" &&
    (value.species === "DOG" || value.species === "CAT") &&
    typeof value.name === "string" &&
    typeof value.breed === "string" &&
    typeof value.sex === "string" &&
    typeof value.birthDateMillis === "number" &&
    (
      value.weightKg === null ||
      typeof value.weightKg === "number"
    ) &&
    typeof value.vaccinated === "boolean"
  )
}

function isLogInput(value: unknown): value is LogInput {
  if (!isRecord(value)) {
    return false
  }

  return (
    typeof value.id === "string" &&
    typeof value.petId === "string" &&
    typeof value.date === "string" &&
    typeof value.type === "string" &&
    typeof value.note === "string" &&
    typeof value.createdAtMillis === "number"
  )
}

function isRecord(value: unknown): value is Record<string, unknown> {
  return (
    typeof value === "object" &&
    value !== null &&
    !Array.isArray(value)
  )
}

function parsePositiveInteger(
  value: string | undefined,
  fallback: number,
): number {
  const parsed = Number.parseInt(value ?? "", 10)
  return Number.isFinite(parsed) && parsed > 0
    ? parsed
    : fallback
}

function buildProviderUrl(baseUrl: string): string {
  return (
    `${baseUrl.replace(/\/+$/, "")}` +
    "/chat/completions" +
    "?api-version=2024-05-01-preview"
  )
}

function buildPrompt(input: ChatRequest): string {
  const petContext = input.selectedPets.length === 0
    ? [
      "Chat context:",
      "No specific pets were selected.",
      "Treat this as a general pet-care question for cats and dogs unless the user says otherwise.",
    ].join("\n")
    : [
      "Selected pets:",
      ...input.selectedPets.map((pet, index) => [
        `${index + 1}.`,
        `Name: ${pet.name || "Unknown"}`,
        `Species: ${pet.species}`,
        `Breed: ${pet.breed || "Unknown"}`,
        `Sex: ${pet.sex || "Unknown"}`,
        `Age: ${formatPetAge(pet.birthDateMillis)}`,
        `Weight (kg): ${pet.weightKg ?? "Unknown"}`,
        `Vaccinated: ${pet.vaccinated ? "Yes" : "No"}`,
      ].join("\n")),
    ].join("\n\n")

  const logsContext = input.relatedLogs.length === 0
    ? "Recent logs: No recent logs are available for the selected context."
    : [
      "Recent logs related to the selected context:",
      ...input.relatedLogs.map((log) =>
        `- Date: ${log.date} | Pet ID: ${log.petId} | Type: ${log.type} | Note: ${log.note}`
      ),
    ].join("\n")

  return [
    petContext,
    logsContext,
    "User question:",
    input.userMessage,
  ].join("\n\n")
}

function formatPetAge(birthDateMillis: number): string {
  if (!Number.isFinite(birthDateMillis) || birthDateMillis <= 0) {
    return "Unknown"
  }

  const birth = new Date(birthDateMillis)
  if (Number.isNaN(birth.getTime())) {
    return "Unknown"
  }

  const today = new Date()
  let years = today.getUTCFullYear() - birth.getUTCFullYear()
  let months = today.getUTCMonth() - birth.getUTCMonth()

  if (today.getUTCDate() < birth.getUTCDate()) {
    months -= 1
  }

  if (months < 0) {
    years -= 1
    months += 12
  }

  if (years > 0 && months > 0) {
    return `${years} year(s), ${months} month(s)`
  }

  if (years > 0) {
    return `${years} year(s)`
  }

  if (months > 0) {
    return `${months} month(s)`
  }

  const days = Math.max(
    0,
    Math.floor(
      (today.getTime() - birth.getTime()) /
        (24 * 60 * 60 * 1_000),
    ),
  )

  return `${days} day(s)`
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
  )
}
