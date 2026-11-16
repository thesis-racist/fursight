// Text embeddings from the Edge Runtime's built-in gte-small model (384 numbers per text).
// Shared by pet-care-chat (embeds the question) and knowledge-ingest (embeds each passage),
// so both sides always use the same model and settings. The text never leaves Supabase.

export const EMBEDDING_DIMENSIONS = 384;
const EMBEDDING_MODEL = "gte-small";
const DEFAULT_TIMEOUT_MILLIS = 4_000;

type EmbeddingSession = {
  run(
    input: string,
    options: { mean_pool: boolean; normalize: boolean },
  ): Promise<unknown>;
};

type EdgeRuntimeAi = {
  Session: new (model: string) => EmbeddingSession;
};

export type Embedder = (text: string) => Promise<number[] | null>;

let session: EmbeddingSession | null = null;

/** The embedding, or null when the model is unavailable, slow or returns something unexpected. */
export async function embedText(
  text: string,
  timeoutMillis: number = DEFAULT_TIMEOUT_MILLIS,
): Promise<number[] | null> {
  const input = text.trim();
  if (!input) return null;

  const ai = (globalThis as { Supabase?: { ai?: EdgeRuntimeAi } }).Supabase?.ai;
  if (!ai) return null;

  let timeoutId: ReturnType<typeof setTimeout> | undefined;
  try {
    session ??= new ai.Session(EMBEDDING_MODEL);
    const timeout = new Promise<null>((resolve) => {
      timeoutId = setTimeout(() => resolve(null), timeoutMillis);
    });
    const output = await Promise.race([
      session.run(input, { mean_pool: true, normalize: true }),
      timeout,
    ]);
    return toEmbedding(output);
  } catch (_) {
    return null;
  } finally {
    clearTimeout(timeoutId);
  }
}

/** Accepts only a full-length list of finite numbers. */
export function toEmbedding(value: unknown): number[] | null {
  if (!Array.isArray(value) || value.length !== EMBEDDING_DIMENSIONS) {
    return null;
  }
  return value.every((item) =>
      typeof item === "number" && Number.isFinite(item)
    )
    ? value as number[]
    : null;
}

/** pgvector's text form, e.g. "[0.1,0.2]". */
export function toVectorLiteral(embedding: number[]): string {
  return `[${embedding.join(",")}]`;
}
