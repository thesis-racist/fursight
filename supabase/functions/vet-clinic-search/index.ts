import { createClient } from "@supabase/supabase-js";
import { normalizeClinics } from "./geoapify.ts";

type SearchRequest = {
  latitude: number;
  longitude: number;
  radiusMeters: number;
  maxResults: number;
};

type GeoapifyFeature = {
  properties?: {
    place_id?: unknown;
    name?: unknown;
    formatted?: unknown;
    lat?: unknown;
    lon?: unknown;
    distance?: unknown;
  };
};

type GeoapifyResponse = {
  features?: unknown;
};

type VetClinic = {
  placeId: string;
  name: string;
  address: string;
  latitude: number;
  longitude: number;
  distanceMeters: number;
  mapsUri: string;
  businessStatus: string | null;
};

const corsHeaders = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers":
    "authorization, x-client-info, apikey, content-type",
  "Access-Control-Allow-Methods": "POST, OPTIONS",
};

const responseHeaders = {
  ...corsHeaders,
  "Content-Type": "application/json",
  "Cache-Control": "private, no-store, max-age=0",
  "Pragma": "no-cache",
};

const GEOAPIFY_PLACES_URL = "https://api.geoapify.com/v2/places";
const GEOAPIFY_CATEGORY = "pet.veterinary";

const DEFAULT_RADIUS_METERS = 5_000;
const MIN_RADIUS_METERS = 500;
const MAX_RADIUS_METERS = 20_000;
const DEFAULT_MAX_RESULTS = 10;
const MAX_RESULTS = 20;
const DEFAULT_REQUESTS_PER_HOUR = 30;
const PROVIDER_TIMEOUT_MILLIS = 10_000;

Deno.serve(async (request) => {
  if (request.method === "OPTIONS") {
    return new Response("ok", { headers: responseHeaders });
  }

  if (request.method !== "POST") {
    return jsonResponse({ error: "Method not allowed" }, 405);
  }

  const authorization = request.headers.get("Authorization");

  if (!authorization) {
    return jsonResponse({ error: "Unauthorized" }, 401);
  }

  const supabaseUrl = Deno.env.get("SUPABASE_URL") ?? "";
  const anonKey = Deno.env.get("SUPABASE_ANON_KEY") ?? "";
  const serviceRoleKey = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY") ?? "";

  if (!supabaseUrl || !anonKey || !serviceRoleKey) {
    return jsonResponse({ error: "Service unavailable" }, 503);
  }

  const userClient = createClient(supabaseUrl, anonKey, {
    global: { headers: { Authorization: authorization } },
    auth: { autoRefreshToken: false, persistSession: false },
  });

  const {
    data: { user },
    error: userError,
  } = await userClient.auth.getUser();

  if (userError || !user) {
    return jsonResponse({ error: "Unauthorized" }, 401);
  }

  const parsedRequest = await readSearchRequest(request);

  if (!parsedRequest.ok) {
    return jsonResponse({ error: parsedRequest.error }, 400);
  }

  const adminClient = createClient(supabaseUrl, serviceRoleKey, {
    auth: { autoRefreshToken: false, persistSession: false },
  });

  const requestLimit = parsePositiveInteger(
    Deno.env.get("VET_SEARCH_REQUESTS_PER_HOUR"),
    DEFAULT_REQUESTS_PER_HOUR,
  );

  const { data: allowed, error: quotaError } = await adminClient.rpc(
    "consume_vet_search_quota",
    { p_user_id: user.id, p_limit: requestLimit },
  );

  if (quotaError) {
    return jsonResponse({ error: "Service unavailable" }, 503);
  }

  if (allowed !== true) {
    return jsonResponse({ error: "Rate limit exceeded" }, 429);
  }

  const geoapifyApiKey = Deno.env.get("GEOAPIFY_API_KEY") ?? "";

  if (!geoapifyApiKey) {
    return jsonResponse({ error: "Service unavailable" }, 503);
  }

  const { latitude, longitude, radiusMeters, maxResults } = parsedRequest.value;

  // Geoapify Places API uses GET with query parameters.
  // filter=circle:lon,lat,radius  (note: longitude first, then latitude)
  // bias=proximity:lon,lat orders results by distance from the user.
  const url = new URL(GEOAPIFY_PLACES_URL);
  url.searchParams.set("categories", GEOAPIFY_CATEGORY);
  url.searchParams.set(
    "filter",
    `circle:${longitude},${latitude},${radiusMeters}`,
  );
  url.searchParams.set("bias", `proximity:${longitude},${latitude}`);
  url.searchParams.set("limit", String(maxResults));
  url.searchParams.set("lang", "en");
  url.searchParams.set("apiKey", geoapifyApiKey);

  const abortController = new AbortController();
  const timeoutId = setTimeout(
    () => abortController.abort(),
    PROVIDER_TIMEOUT_MILLIS,
  );

  try {
    const providerResponse = await fetch(url.toString(), {
      method: "GET",
      headers: { "Accept": "application/json" },
      signal: abortController.signal,
    });

    if (!providerResponse.ok) {
      return jsonResponse({ error: "Clinic search unavailable" }, 502);
    }

    const providerBody = await providerResponse.json() as GeoapifyResponse;

    const clinics = normalizeClinics(providerBody, parsedRequest.value);

    return jsonResponse({
      clinics,
      source: "Geoapify",
      searchedRadiusMeters: radiusMeters,
    });
  } catch (_) {
    return jsonResponse({ error: "Clinic search unavailable" }, 502);
  } finally {
    clearTimeout(timeoutId);
  }
});

// ---------------------------------------------------------------------------
// Request parsing — unchanged from original
// ---------------------------------------------------------------------------

async function readSearchRequest(
  request: Request,
): Promise<{ ok: true; value: SearchRequest } | { ok: false; error: string }> {
  let input: unknown;

  try {
    input = await request.json();
  } catch (_) {
    return { ok: false, error: "Invalid JSON body" };
  }

  if (!isRecord(input)) {
    return { ok: false, error: "Invalid request body" };
  }

  const latitude = readFiniteNumber(input.latitude);
  const longitude = readFiniteNumber(input.longitude);

  if (
    latitude === null || latitude < -90 || latitude > 90 ||
    longitude === null || longitude < -180 || longitude > 180
  ) {
    return { ok: false, error: "Invalid search location" };
  }

  const radiusMeters = input.radiusMeters === undefined
    ? DEFAULT_RADIUS_METERS
    : readInteger(input.radiusMeters);

  if (
    radiusMeters === null ||
    radiusMeters < MIN_RADIUS_METERS ||
    radiusMeters > MAX_RADIUS_METERS
  ) {
    return { ok: false, error: "Invalid search radius" };
  }

  const maxResults = input.maxResults === undefined
    ? DEFAULT_MAX_RESULTS
    : readInteger(input.maxResults);

  if (maxResults === null || maxResults < 1 || maxResults > MAX_RESULTS) {
    return { ok: false, error: "Invalid result limit" };
  }

  return { ok: true, value: { latitude, longitude, radiusMeters, maxResults } };
}

// ---------------------------------------------------------------------------
// Geoapify response normalisation
// ---------------------------------------------------------------------------

function normalizeClinics(
  response: GeoapifyResponse,
  request: SearchRequest,
): VetClinic[] {
  if (!Array.isArray(response.features)) {
    return [];
  }

  return response.features
    .map((feature) => normalizeClinic(feature))
    .filter((clinic): clinic is VetClinic => clinic !== null)
    .sort((a, b) => a.distanceMeters - b.distanceMeters)
    .slice(0, request.maxResults);
}

function normalizeClinic(value: unknown): VetClinic | null {
  if (!isRecord(value)) return null;

  const feature = value as GeoapifyFeature;
  const props = feature.properties;

  if (!isRecord(props)) return null;

  const placeId = typeof props.place_id === "string"
    ? props.place_id.trim()
    : "";

  const name = typeof props.name === "string" ? props.name.trim() : "";

  const address = typeof props.formatted === "string"
    ? props.formatted.trim()
    : "";

  const latitude = readFiniteNumber(props.lat);
  const longitude = readFiniteNumber(props.lon);

  // Geoapify returns distance in meters when bias=proximity is set
  const rawDistance = readFiniteNumber(props.distance);
  const distanceMeters = rawDistance !== null ? Math.round(rawDistance) : 0;

  if (!placeId || !name || latitude === null || longitude === null) {
    return null;
  }

  // Google Maps coordinate search URL — works on any device, no API key required
  const mapsUri =
    `https://www.google.com/maps/search/?api=1&query=${latitude},${longitude}`;

  return {
    placeId,
    name,
    address,
    latitude,
    longitude,
    distanceMeters,
    mapsUri,
    // Geoapify does not expose a business status field; null is safe here
    businessStatus: null,
  };
}

// ---------------------------------------------------------------------------
// Shared utilities — unchanged from original
// ---------------------------------------------------------------------------

function readFiniteNumber(value: unknown): number | null {
  return typeof value === "number" && Number.isFinite(value) ? value : null;
}

function readInteger(value: unknown): number | null {
  return typeof value === "number" && Number.isInteger(value) ? value : null;
}

function parsePositiveInteger(
  value: string | undefined,
  fallback: number,
): number {
  const parsed = Number.parseInt(value ?? "", 10);
  return Number.isFinite(parsed) && parsed > 0 ? parsed : fallback;
}

function isRecord(value: unknown): value is Record<string, unknown> {
  return typeof value === "object" && value !== null && !Array.isArray(value);
}

function jsonResponse(
  body: Record<string, unknown>,
  status = 200,
): Response {
  return new Response(JSON.stringify(body), {
    status,
    headers: responseHeaders,
  });
}
