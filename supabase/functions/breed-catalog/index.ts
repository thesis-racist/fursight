import { createClient } from "@supabase/supabase-js";
import { extractBreedNames, extractBreedWeightRanges } from "./mapping.ts";

type BreedWeightRange = { minimum_kg: number; maximum_kg: number };

type BreedCatalog = {
  dogs: string[] | null;
  cats: string[] | null;
  dog_weight_ranges: Record<string, BreedWeightRange>;
  cat_weight_ranges: Record<string, BreedWeightRange>;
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

const DOG_BREEDS_URL = "https://api.thedogapi.com/v1/breeds";
const CAT_BREEDS_URL = "https://api.thecatapi.com/v1/breeds";

const PROVIDER_TIMEOUT_MILLIS = 10_000;
const CATALOG_CACHE_TTL_MILLIS = 24 * 60 * 60 * 1000;

// Survives warm isolate invocations; a cold start refetches from the providers.
let catalogCache: BreedCatalog & { cachedAt: number } | null = null;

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

  if (!supabaseUrl || !anonKey) {
    return jsonResponse({ error: "Service unavailable" }, 503);
  }

  // Gateway JWT verification alone would also accept the public anon key;
  // getUser() confirms the caller is an actual Supabase user.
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

  if (
    catalogCache !== null &&
    Date.now() - catalogCache.cachedAt < CATALOG_CACHE_TTL_MILLIS
  ) {
    return jsonResponse({
      dogs: catalogCache.dogs,
      cats: catalogCache.cats,
      dog_weight_ranges: catalogCache.dog_weight_ranges,
      cat_weight_ranges: catalogCache.cat_weight_ranges,
    });
  }

  const dogApiKey = Deno.env.get("THE_DOG_API_KEY") ?? "";
  const catApiKey = Deno.env.get("THE_CAT_API_KEY") ?? "";

  if (!dogApiKey || !catApiKey) {
    return jsonResponse({ error: "Service unavailable" }, 503);
  }

  const [dogsResult, catsResult] = await Promise.allSettled([
    fetchBreedData(DOG_BREEDS_URL, dogApiKey),
    fetchBreedData(CAT_BREEDS_URL, catApiKey),
  ]);

  const dogs = dogsResult.status === "fulfilled"
    ? dogsResult.value.names
    : null;
  const cats = catsResult.status === "fulfilled"
    ? catsResult.value.names
    : null;
  const dogWeightRanges = dogsResult.status === "fulfilled"
    ? dogsResult.value.weightRanges
    : {};
  const catWeightRanges = catsResult.status === "fulfilled"
    ? catsResult.value.weightRanges
    : {};

  if (dogs === null && cats === null) {
    return jsonResponse({ error: "Breed data unavailable" }, 502);
  }

  // Only complete catalogs are worth caching; partial results are retried.
  if (dogs !== null && cats !== null) {
    catalogCache = {
      dogs,
      cats,
      dog_weight_ranges: dogWeightRanges,
      cat_weight_ranges: catWeightRanges,
      cachedAt: Date.now(),
    };
  }

  return jsonResponse({
    dogs,
    cats,
    dog_weight_ranges: dogWeightRanges,
    cat_weight_ranges: catWeightRanges,
  });
});

async function fetchBreedData(
  url: string,
  apiKey: string,
): Promise<{
  names: string[];
  weightRanges: Record<string, BreedWeightRange>;
}> {
  const abortController = new AbortController();
  const timeoutId = setTimeout(
    () => abortController.abort(),
    PROVIDER_TIMEOUT_MILLIS,
  );

  try {
    const providerResponse = await fetch(url, {
      method: "GET",
      headers: {
        "Accept": "application/json",
        "x-api-key": apiKey,
      },
      signal: abortController.signal,
    });

    if (!providerResponse.ok) {
      throw new Error("Breed provider request failed");
    }

    const providerBody: unknown = await providerResponse.json();
    const names = extractBreedNames(providerBody);

    if (names.length === 0) {
      throw new Error("Breed provider returned no usable breeds");
    }

    return {
      names,
      weightRanges: extractBreedWeightRanges(providerBody),
    };
  } finally {
    clearTimeout(timeoutId);
  }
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
