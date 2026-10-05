import { createClient } from "@supabase/supabase-js";
import type { SupabaseClient } from "@supabase/supabase-js";

// See pet-care-chat: a loose client alias keeps Storage calls typed as any
// instead of the unknown/never schema that ReturnType<typeof createClient>
// resolves to under TypeScript.
// deno-lint-ignore no-explicit-any
type AppClient = SupabaseClient<any, any, any, any, any>;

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

const FOLDER_BUCKETS = ["pet-images", "medical-records"] as const;
const MAX_LIST_PAGES = 50;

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

  const adminClient = createClient(supabaseUrl, serviceRoleKey, {
    auth: { autoRefreshToken: false, persistSession: false },
  });

  // The caller's id comes only from the verified token. No request body is
  // read, so a user cannot target somebody else's account.
  const userId = user.id;
  const prefix = `${userId}/`;

  // Storage objects are not removed by the auth.users cascade, so they must be
  // purged first: once the auth row is gone the row-level context needed to
  // reach these objects is gone too.
  for (const bucket of FOLDER_BUCKETS) {
    await removeFolder(adminClient, bucket, prefix);
  }

  await removeFlatAvatarObjects(adminClient, userId);

  const { error: deleteError } = await adminClient.auth.admin.deleteUser(
    userId,
  );

  if (deleteError) {
    return jsonResponse({ error: "Account deletion unavailable" }, 503);
  }

  return jsonResponse({ deleted: true });
});

async function removeFolder(
  client: AppClient,
  bucket: string,
  prefix: string,
): Promise<void> {
  for (let page = 0; page < MAX_LIST_PAGES; page++) {
    const { data, error } = await client.storage.from(bucket).list(prefix, {
      limit: 1000,
    });

    if (error || !data || data.length === 0) {
      return;
    }

    // Entries without an id are deeper folders rather than files. Listing them
    // is deferred until their own turn so nested folders are emptied too.
    const files = data.filter((entry) => entry.id !== null);
    const folders = data.filter((entry) => entry.id === null);

    if (files.length > 0) {
      const paths = files.map((entry) => `${prefix}${entry.name}`);
      await client.storage.from(bucket).remove(paths);
    }

    for (const folder of folders) {
      await removeFolder(client, bucket, `${prefix}${folder.name}/`);
    }
  }
}

async function removeFlatAvatarObjects(
  client: AppClient,
  userId: string,
): Promise<void> {
  const bucket = client.storage.from("avatars");

  // Older uploads used a flat "<user-id>_<timestamp>.jpg" name and newer ones
  // use a "<user-id>/" folder, so both layouts are cleared.
  const { data, error } = await bucket.list("", { limit: 1000 });

  if (error || !data) {
    return;
  }

  const owned = data
    .filter((entry) =>
      entry.name.startsWith(`${userId}_`) || entry.name === userId
    )
    .map((entry) => entry.name);

  if (owned.length > 0) {
    await bucket.remove(owned);
  }

  await removeFolder(client, "avatars", `${userId}/`);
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
