// Fills FurSight AI's knowledge base (owner decision, 2026-11-15).
//
// The team's import script sends the book's passages here in small batches. Each passage is
// embedded with the same gte-small model the chat uses for questions, then stored in
// knowledge_passages. Sending the same passage again updates it instead of duplicating it.
//
// This is an operator tool, not an app feature: every request must carry the
// KNOWLEDGE_INGEST_SECRET, and the app never calls it.

import { createClient } from "@supabase/supabase-js";
import { embedText, toVectorLiteral } from "../_shared/embedding.ts";
import { embeddingInput, readIngestBatch } from "./passages.ts";

const jsonHeaders = {
  "Content-Type": "application/json",
  "Cache-Control": "private, no-store, max-age=0",
};

const MIN_SECRET_CHARS = 32;
const MAX_BODY_BYTES = 256_000;
// A passage is far longer than a question, so embedding it gets more time.
const PASSAGE_EMBEDDING_TIMEOUT_MILLIS = 20_000;

Deno.serve(async (request) => {
  if (request.method !== "POST") {
    return jsonResponse({ error: "Method not allowed" }, 405);
  }

  const expectedSecret = Deno.env.get("KNOWLEDGE_INGEST_SECRET") ?? "";
  const suppliedSecret = request.headers.get("x-fursight-ingest-secret") ?? "";

  if (
    expectedSecret.length < MIN_SECRET_CHARS ||
    !constantTimeEquals(suppliedSecret, expectedSecret)
  ) {
    return jsonResponse({ error: "Unauthorized" }, 401);
  }

  const supabaseUrl = Deno.env.get("SUPABASE_URL") ?? "";
  const serviceRoleKey = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY") ?? "";
  if (!supabaseUrl || !serviceRoleKey) {
    return jsonResponse({ error: "Service unavailable" }, 503);
  }

  const text = await request.text();
  if (new TextEncoder().encode(text).length > MAX_BODY_BYTES) {
    return jsonResponse({ error: "Request body is too large" }, 413);
  }

  let body: unknown;
  try {
    body = JSON.parse(text);
  } catch (_) {
    return jsonResponse({ error: "Body must be valid JSON" }, 400);
  }

  const batch = readIngestBatch(body);
  if (!batch.ok) return jsonResponse({ error: batch.error }, 400);

  // Embed everything first: a passage without an embedding would be invisible to the
  // meaning search, so the batch is stored only when every passage has one.
  const rows = [];
  for (const passage of batch.value.passages) {
    const embedding = await embedText(
      embeddingInput(passage),
      PASSAGE_EMBEDDING_TIMEOUT_MILLIS,
    );
    if (!embedding) {
      return jsonResponse({ error: "Embedding model unavailable" }, 502);
    }
    rows.push({
      source_title: batch.value.sourceTitle,
      chapter: passage.chapter,
      section: passage.section,
      page_start: passage.pageStart,
      page_end: passage.pageEnd,
      species: passage.species,
      content: passage.content,
      embedding: toVectorLiteral(embedding),
    });
  }

  const adminClient = createClient(supabaseUrl, serviceRoleKey, {
    auth: { autoRefreshToken: false, persistSession: false },
  });

  const { error } = await adminClient
    .from("knowledge_passages")
    .upsert(rows, { onConflict: "content_hash" });

  if (error) return jsonResponse({ error: "Could not store passages" }, 503);

  return jsonResponse({ stored: rows.length });
});

function constantTimeEquals(left: string, right: string): boolean {
  const encoder = new TextEncoder();
  const a = encoder.encode(left);
  const b = encoder.encode(right);
  let difference = a.length ^ b.length;
  const length = Math.max(a.length, b.length);
  for (let index = 0; index < length; index++) {
    difference |= (a[index] ?? 0) ^ (b[index] ?? 0);
  }
  return difference === 0;
}

function jsonResponse(body: unknown, status = 200): Response {
  return new Response(JSON.stringify(body), { status, headers: jsonHeaders });
}
