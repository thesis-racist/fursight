import { createClient } from "@supabase/supabase-js"

type SearchRequest = {
  latitude: number
  longitude: number
  radiusMeters: number
  maxResults: number
}

type GooglePlace = {
  id?: unknown
  displayName?: {
    text?: unknown
  }
  formattedAddress?: unknown
  location?: {
    latitude?: unknown
    longitude?: unknown
  }
  googleMapsUri?: unknown
  businessStatus?: unknown
}

type GooglePlacesResponse = {
  places?: unknown
}

type VetClinic = {
  placeId: string
  name: string
  address: string
  latitude: number
  longitude: number
  distanceMeters: number
  googleMapsUri: string
  businessStatus: string | null
}

const corsHeaders = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers":
    "authorization, x-client-info, apikey, content-type",
  "Access-Control-Allow-Methods": "POST, OPTIONS",
}

const responseHeaders = {
  ...corsHeaders,
  "Content-Type": "application/json",
  "Cache-Control": "private, no-store, max-age=0",
  "Pragma": "no-cache",
}

const PLACES_NEARBY_URL =
  "https://places.googleapis.com/v1/places:searchNearby"

const PLACES_FIELD_MASK = [
  "places.id",
  "places.displayName",
  "places.formattedAddress",
  "places.location",
  "places.googleMapsUri",
  "places.businessStatus",
].join(",")

const DEFAULT_RADIUS_METERS = 5_000
const MIN_RADIUS_METERS = 500
const MAX_RADIUS_METERS = 20_000
const DEFAULT_MAX_RESULTS = 10
const MAX_RESULTS = 20
const DEFAULT_REQUESTS_PER_HOUR = 30
const PROVIDER_TIMEOUT_MILLIS = 10_000

Deno.serve(async (request) => {
  if (request.method === "OPTIONS") {
    return new Response("ok", {
      headers: responseHeaders,
    })
  }

  if (request.method !== "POST") {
    return jsonResponse(
      { error: "Method not allowed" },
      405,
    )
  }

  const authorization =
    request.headers.get("Authorization")

  if (!authorization) {
    return jsonResponse(
      { error: "Unauthorized" },
      401,
    )
  }

  const supabaseUrl =
    Deno.env.get("SUPABASE_URL") ?? ""

  const anonKey =
    Deno.env.get("SUPABASE_ANON_KEY") ?? ""

  const serviceRoleKey =
    Deno.env.get("SUPABASE_SERVICE_ROLE_KEY") ?? ""

  if (
    !supabaseUrl ||
    !anonKey ||
    !serviceRoleKey
  ) {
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

  const parsedRequest =
    await readSearchRequest(request)

  if (!parsedRequest.ok) {
    return jsonResponse(
      { error: parsedRequest.error },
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
    Deno.env.get(
      "VET_SEARCH_REQUESTS_PER_HOUR",
    ),
    DEFAULT_REQUESTS_PER_HOUR,
  )

  const {
    data: allowed,
    error: quotaError,
  } = await adminClient.rpc(
    "consume_vet_search_quota",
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

  const placesApiKey =
    Deno.env.get("GOOGLE_PLACES_API_KEY") ?? ""

  if (!placesApiKey) {
    return jsonResponse(
      { error: "Service unavailable" },
      503,
    )
  }

  const abortController =
    new AbortController()

  const timeoutId = setTimeout(
    () => abortController.abort(),
    PROVIDER_TIMEOUT_MILLIS,
  )

  try {
    const providerResponse = await fetch(
      PLACES_NEARBY_URL,
      {
        method: "POST",
        headers: {
          "Content-Type": "application/json",
          "X-Goog-Api-Key": placesApiKey,
          "X-Goog-FieldMask":
            PLACES_FIELD_MASK,
        },
        body: JSON.stringify({
          includedTypes: [
            "veterinary_care",
          ],
          maxResultCount:
            parsedRequest.value.maxResults,
          rankPreference: "DISTANCE",
          locationRestriction: {
            circle: {
              center: {
                latitude:
                  parsedRequest.value.latitude,
                longitude:
                  parsedRequest.value.longitude,
              },
              radius:
                parsedRequest.value.radiusMeters,
            },
          },
        }),
        signal: abortController.signal,
      },
    )

    if (!providerResponse.ok) {
      return jsonResponse(
        { error: "Clinic search unavailable" },
        502,
      )
    }

    const providerBody =
      await providerResponse.json() as
        GooglePlacesResponse

    const clinics = normalizeClinics(
      providerBody,
      parsedRequest.value,
    )

    return jsonResponse({
      clinics,
      source: "Google Maps",
      searchedRadiusMeters:
        parsedRequest.value.radiusMeters,
    })
  } catch (_) {
    return jsonResponse(
      { error: "Clinic search unavailable" },
      502,
    )
  } finally {
    clearTimeout(timeoutId)
  }
})

async function readSearchRequest(
  request: Request,
): Promise<
  | {
    ok: true
    value: SearchRequest
  }
  | {
    ok: false
    error: string
  }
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

  const latitude =
    readFiniteNumber(input.latitude)

  const longitude =
    readFiniteNumber(input.longitude)

  if (
    latitude === null ||
    latitude < -90 ||
    latitude > 90 ||
    longitude === null ||
    longitude < -180 ||
    longitude > 180
  ) {
    return {
      ok: false,
      error: "Invalid search location",
    }
  }

  const radiusMeters =
    input.radiusMeters === undefined
      ? DEFAULT_RADIUS_METERS
      : readInteger(input.radiusMeters)

  if (
    radiusMeters === null ||
    radiusMeters < MIN_RADIUS_METERS ||
    radiusMeters > MAX_RADIUS_METERS
  ) {
    return {
      ok: false,
      error: "Invalid search radius",
    }
  }

  const maxResults =
    input.maxResults === undefined
      ? DEFAULT_MAX_RESULTS
      : readInteger(input.maxResults)

  if (
    maxResults === null ||
    maxResults < 1 ||
    maxResults > MAX_RESULTS
  ) {
    return {
      ok: false,
      error: "Invalid result limit",
    }
  }

  return {
    ok: true,
    value: {
      latitude,
      longitude,
      radiusMeters,
      maxResults,
    },
  }
}

function normalizeClinics(
  response: GooglePlacesResponse,
  request: SearchRequest,
): VetClinic[] {
  if (!Array.isArray(response.places)) {
    return []
  }

  return response.places
    .map((place) =>
      normalizeClinic(
        place,
        request.latitude,
        request.longitude,
      )
    )
    .filter(
      (clinic): clinic is VetClinic =>
        clinic !== null,
    )
    .sort(
      (left, right) =>
        left.distanceMeters -
        right.distanceMeters,
    )
    .slice(0, request.maxResults)
}

function normalizeClinic(
  value: unknown,
  originLatitude: number,
  originLongitude: number,
): VetClinic | null {
  if (!isRecord(value)) {
    return null
  }

  const place = value as GooglePlace

  const placeId =
    typeof place.id === "string"
      ? place.id.trim()
      : ""

  const name =
    isRecord(place.displayName) &&
      typeof place.displayName.text === "string"
      ? place.displayName.text.trim()
      : ""

  const address =
    typeof place.formattedAddress === "string"
      ? place.formattedAddress.trim()
      : ""

  const latitude =
    isRecord(place.location)
      ? readFiniteNumber(
        place.location.latitude,
      )
      : null

  const longitude =
    isRecord(place.location)
      ? readFiniteNumber(
        place.location.longitude,
      )
      : null

  const googleMapsUri =
    typeof place.googleMapsUri === "string"
      ? place.googleMapsUri.trim()
      : ""

  const businessStatus =
    typeof place.businessStatus === "string"
      ? place.businessStatus
      : null

  if (
    !placeId ||
    !name ||
    latitude === null ||
    longitude === null ||
    !googleMapsUri ||
    businessStatus ===
      "CLOSED_PERMANENTLY"
  ) {
    return null
  }

  return {
    placeId,
    name,
    address,
    latitude,
    longitude,
    distanceMeters:
      calculateDistanceMeters(
        originLatitude,
        originLongitude,
        latitude,
        longitude,
      ),
    googleMapsUri,
    businessStatus,
  }
}

function calculateDistanceMeters(
  startLatitude: number,
  startLongitude: number,
  endLatitude: number,
  endLongitude: number,
): number {
  const earthRadiusMeters = 6_371_000

  const latitudeDelta =
    degreesToRadians(
      endLatitude - startLatitude,
    )

  const longitudeDelta =
    degreesToRadians(
      endLongitude - startLongitude,
    )

  const startLatitudeRadians =
    degreesToRadians(startLatitude)

  const endLatitudeRadians =
    degreesToRadians(endLatitude)

  const haversine =
    Math.sin(latitudeDelta / 2) ** 2 +
    Math.cos(startLatitudeRadians) *
      Math.cos(endLatitudeRadians) *
      Math.sin(longitudeDelta / 2) ** 2

  const centralAngle =
    2 * Math.atan2(
      Math.sqrt(haversine),
      Math.sqrt(1 - haversine),
    )

  return Math.round(
    earthRadiusMeters * centralAngle,
  )
}

function degreesToRadians(
  value: number,
): number {
  return value * Math.PI / 180
}

function readFiniteNumber(
  value: unknown,
): number | null {
  return (
    typeof value === "number" &&
    Number.isFinite(value)
  )
    ? value
    : null
}

function readInteger(
  value: unknown,
): number | null {
  return (
    typeof value === "number" &&
    Number.isInteger(value)
  )
    ? value
    : null
}

function parsePositiveInteger(
  value: string | undefined,
  fallback: number,
): number {
  const parsed =
    Number.parseInt(value ?? "", 10)

  return (
    Number.isFinite(parsed) &&
    parsed > 0
  )
    ? parsed
    : fallback
}

function isRecord(
  value: unknown,
): value is Record<string, unknown> {
  return (
    typeof value === "object" &&
    value !== null &&
    !Array.isArray(value)
  )
}

function jsonResponse(
  body: Record<string, unknown>,
  status = 200,
): Response {
  return new Response(
    JSON.stringify(body),
    {
      status,
      headers: responseHeaders,
    },
  )
}
