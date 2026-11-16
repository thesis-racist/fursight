// Checks one import batch before anything is embedded or stored.

export type PassageInput = {
  chapter: string | null;
  section: string;
  pageStart: number | null;
  pageEnd: number | null;
  species: "DOG" | "CAT" | "BOTH";
  content: string;
};

export type IngestBatch = {
  sourceTitle: string;
  passages: PassageInput[];
};

export type BatchResult =
  | { ok: true; value: IngestBatch }
  | { ok: false; error: string };

// Small batches keep one request well inside the Edge Function limits, because every
// passage is embedded before the batch is stored.
export const MAX_PASSAGES_PER_BATCH = 10;
const MAX_LABEL_CHARS = 200;
const MIN_CONTENT_CHARS = 40;
const MAX_CONTENT_CHARS = 4000;

export function readIngestBatch(body: unknown): BatchResult {
  if (!isRecord(body)) return invalid("Body must be a JSON object");

  const sourceTitle = label(body.sourceTitle);
  if (!sourceTitle) {
    return invalid("sourceTitle is required (1 to 200 characters)");
  }

  if (!Array.isArray(body.passages) || body.passages.length === 0) {
    return invalid("passages must be a non-empty list");
  }
  if (body.passages.length > MAX_PASSAGES_PER_BATCH) {
    return invalid(
      `Send at most ${MAX_PASSAGES_PER_BATCH} passages per request`,
    );
  }

  const passages: PassageInput[] = [];
  for (const [index, raw] of body.passages.entries()) {
    const at = `passages[${index}]`;
    if (!isRecord(raw)) return invalid(`${at} must be an object`);

    const section = label(raw.section);
    if (!section) {
      return invalid(`${at}.section is required (1 to 200 characters)`);
    }

    const chapter = raw.chapter === undefined || raw.chapter === null
      ? null
      : label(raw.chapter);
    if (raw.chapter !== undefined && raw.chapter !== null && !chapter) {
      return invalid(`${at}.chapter must be 1 to 200 characters`);
    }

    const content = typeof raw.content === "string"
      ? raw.content.replace(/\s+/g, " ").trim()
      : "";
    if (
      content.length < MIN_CONTENT_CHARS || content.length > MAX_CONTENT_CHARS
    ) {
      return invalid(
        `${at}.content must be ${MIN_CONTENT_CHARS} to ${MAX_CONTENT_CHARS} characters`,
      );
    }

    const species = raw.species === undefined || raw.species === null
      ? "BOTH"
      : typeof raw.species === "string"
      ? raw.species.toUpperCase()
      : "";
    if (species !== "DOG" && species !== "CAT" && species !== "BOTH") {
      return invalid(`${at}.species must be DOG, CAT or BOTH`);
    }

    const pageStart = page(raw.pageStart);
    const pageEnd = page(raw.pageEnd);
    if (pageStart === undefined || pageEnd === undefined) {
      return invalid(`${at} page numbers must be whole numbers from 1`);
    }
    if (pageStart === null && pageEnd !== null) {
      return invalid(`${at}.pageEnd needs a pageStart`);
    }
    if (pageStart !== null && pageEnd !== null && pageEnd < pageStart) {
      return invalid(`${at}.pageEnd cannot be before pageStart`);
    }

    passages.push({ chapter, section, pageStart, pageEnd, species, content });
  }

  // Postgres refuses an upsert that touches one row twice, and passages are stored once per
  // text. A repeated text inside one batch (a running header, a repeated paragraph) keeps
  // its first occurrence instead of failing the whole batch.
  const seen = new Set<string>();
  const unique = passages.filter((passage) => {
    if (seen.has(passage.content)) return false;
    seen.add(passage.content);
    return true;
  });

  return { ok: true, value: { sourceTitle, passages: unique } };
}

/** The text that is embedded for a passage; the chat embeds questions the same way. */
export function embeddingInput(passage: PassageInput): string {
  return `${passage.section}. ${passage.content}`;
}

function label(value: unknown): string | null {
  if (typeof value !== "string") return null;
  const text = value.replace(/\s+/g, " ").trim();
  return text.length >= 1 && text.length <= MAX_LABEL_CHARS ? text : null;
}

/** A page number, null when absent, undefined when invalid. */
function page(value: unknown): number | null | undefined {
  if (value === undefined || value === null) return null;
  return typeof value === "number" && Number.isInteger(value) && value >= 1
    ? value
    : undefined;
}

function invalid(error: string): BatchResult {
  return { ok: false, error };
}

function isRecord(value: unknown): value is Record<string, unknown> {
  return typeof value === "object" && value !== null && !Array.isArray(value);
}
