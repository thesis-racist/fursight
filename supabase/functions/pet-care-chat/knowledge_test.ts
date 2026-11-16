import {
  buildKnowledgeQuery,
  extractKeywords,
  findKnowledgePassages,
  formatCitation,
  formatReferenceNotes,
  keywordOverlap,
  type KnowledgePassage,
  MAX_PASSAGES,
  MIN_SIMILARITY,
  type PassageSearch,
  speciesHint,
} from "./knowledge.ts";
import {
  EMBEDDING_DIMENSIONS,
  toEmbedding,
  toVectorLiteral,
} from "../_shared/embedding.ts";
import type { PetHealth } from "./healthState.ts";
import { buildProviderMessages, type PetContext } from "./prompt.ts";

function assertEquals<T>(actual: T, expected: T) {
  const a = JSON.stringify(actual);
  const e = JSON.stringify(expected);
  if (a !== e) throw new Error(`Expected ${e}, got ${a}`);
}

function assert(condition: boolean, message: string) {
  if (!condition) throw new Error(message);
}

const BOOK = "Merck/Merial Manual for Pet Health (Home Edition)";

function pet(id: string, species: string, name = "Leo"): PetContext {
  return {
    id,
    species,
    name,
    breed: "Aspin",
    sex: "Male",
    birthDateMillis: 0,
    weightKg: 12,
    vaccinated: true,
    reproductiveStatus: null,
  };
}

function health(concern: PetHealth["concern"]): PetHealth {
  return {
    state: "OBSERVE",
    direction: "FALLING",
    driver: "STOOL",
    silentDays: 0,
    days: [],
    concern,
  };
}

function row(overrides: Record<string, unknown> = {}) {
  return {
    passage_id: "p1",
    source_title: BOOK,
    chapter: "Dogs",
    section: "Digestive Disorders of Dogs",
    page_start: 312,
    page_end: 312,
    content:
      "Diarrhea in dogs is often caused by a sudden change of diet. Vomiting may also occur.",
    score: 0.86,
    matched_by: "MEANING",
    ...overrides,
  };
}

function passage(
  overrides: Partial<KnowledgePassage> = {},
): KnowledgePassage {
  return {
    sourceTitle: BOOK,
    chapter: "Dogs",
    section: "Digestive Disorders of Dogs",
    pageStart: 312,
    pageEnd: 312,
    content: "Diarrhea in dogs is often caused by a sudden change of diet.",
    score: 0.86,
    matchedBy: "MEANING",
    ...overrides,
  };
}

const embedding = Array.from({ length: EMBEDDING_DIMENSIONS }, () => 0.05);

function recordingSearch(result: { data: unknown; error: unknown }) {
  const calls: { name: string; args: Record<string, unknown> }[] = [];
  const search: PassageSearch = (name, args) => {
    calls.push({ name, args });
    return Promise.resolve(result);
  };
  return { search, calls };
}

Deno.test("key words drop stop words, species words and repeats", () => {
  assertEquals(
    extractKeywords(
      "Why is my dog vomiting? The vomiting started after dinner",
    ),
    ["vomiting", "started", "dinner"],
  );
});

Deno.test("key words are capped", () => {
  const many = Array.from(
    { length: 30 },
    (_, i) => `symptom${"x".repeat(i + 1)}`,
  )
    .join(" ");
  assertEquals(extractKeywords(many).length, 12);
});

Deno.test("species comes from the focused pets before the question", () => {
  assertEquals(
    speciesHint("is this normal for a dog?", [pet("1", "CAT")]),
    "CAT",
  );
  assertEquals(speciesHint("how often should I bathe a puppy?", []), "DOG");
  assertEquals(speciesHint("my kitten sneezes", []), "CAT");
  assertEquals(speciesHint("dogs and cats together", []), null);
  assertEquals(
    speciesHint("how are they?", [pet("1", "DOG"), pet("2", "CAT")]),
    null,
  );
  assertEquals(speciesHint("how much water is enough?", []), null);
});

Deno.test("a focused pet's concern is added to the lookup in owner words", () => {
  const query = buildKnowledgeQuery(
    "How is Leo doing?",
    [pet("1", "DOG")],
    {
      "1": health({
        type: "STOOL",
        code: "DIARRHEA",
        loggedOn: "2026-11-15",
        repeated: false,
        urgent: false,
      }),
    },
    "FOCUSED",
  );
  assertEquals(query.species, "DOG");
  assert(query.text.includes("diarrhea"), "concern words reach the lookup");
  assert(query.keywords.includes("diarrhea"), "concern is a key word");
  assert(query.keywordQuery.includes(" OR "), "key words are joined with OR");
});

Deno.test("an overview chat looks up the question only", () => {
  const query = buildKnowledgeQuery(
    "How often should I bathe a dog?",
    [pet("1", "CAT"), pet("2", "CAT")],
    {
      "1": health({
        type: "STOOL",
        code: "DIARRHEA",
        loggedOn: "2026-11-15",
        repeated: false,
        urgent: false,
      }),
    },
    "OVERVIEW",
  );
  assertEquals(query.species, "DOG");
  assert(!query.text.includes("diarrhea"), "household concerns stay out");
});

Deno.test("meaning search sends the embedding and keeps every returned passage", async () => {
  const { search, calls } = recordingSearch({ data: [row()], error: null });
  const query = buildKnowledgeQuery(
    "Why is my dog vomiting?",
    [],
    {},
    "GENERAL",
  );

  const passages = await findKnowledgePassages(
    search,
    query,
    () => Promise.resolve(embedding),
  );

  assertEquals(calls.length, 1);
  assertEquals(calls[0].name, "match_knowledge_passages");
  assertEquals(calls[0].args.p_query_embedding, toVectorLiteral(embedding));
  assertEquals(calls[0].args.p_species, "DOG");
  assertEquals(calls[0].args.p_match_count, MAX_PASSAGES);
  assertEquals(calls[0].args.p_min_similarity, MIN_SIMILARITY);
  assertEquals(passages.length, 1);
  assertEquals(passages[0].section, "Digestive Disorders of Dogs");
  assertEquals(passages[0].pageStart, 312);
});

Deno.test("keyword backup runs when the embedding fails, and needs two shared key words", async () => {
  const rows = [
    row({ matched_by: "KEYWORD", score: 0.4 }),
    row({
      passage_id: "p2",
      matched_by: "KEYWORD",
      section: "Skin Disorders of Dogs",
      content:
        "Itching has many causes. Vomiting is not one of them in most dogs.",
    }),
  ];
  const { search, calls } = recordingSearch({ data: rows, error: null });
  const query = buildKnowledgeQuery(
    "My dog has diarrhea and vomiting",
    [],
    {},
    "GENERAL",
  );

  const passages = await findKnowledgePassages(
    search,
    query,
    () => Promise.reject(new Error("model unavailable")),
  );

  assertEquals(calls[0].args.p_query_embedding, null);
  assertEquals(calls[0].args.p_keyword_query, "diarrhea OR vomiting");
  assertEquals(passages.map((p) => p.section), ["Digestive Disorders of Dogs"]);
  assertEquals(passages[0].matchedBy, "KEYWORD");
});

Deno.test("no embedding and no key words means no lookup", async () => {
  const { search, calls } = recordingSearch({ data: [row()], error: null });
  const query = buildKnowledgeQuery("How are you?", [], {}, "GENERAL");
  const passages = await findKnowledgePassages(
    search,
    query,
    () => Promise.resolve(null),
  );
  assertEquals(passages, []);
  assertEquals(calls.length, 0);
});

Deno.test("a failed or malformed lookup never fails the chat", async () => {
  const query = buildKnowledgeQuery(
    "Why is my dog vomiting?",
    [],
    {},
    "GENERAL",
  );
  const embed = () => Promise.resolve(embedding);

  const failed = recordingSearch({ data: null, error: { message: "boom" } });
  assertEquals(await findKnowledgePassages(failed.search, query, embed), []);

  const malformed = recordingSearch({
    data: [null, { section: "No title" }, row({ content: "  " })],
    error: null,
  });
  assertEquals(await findKnowledgePassages(malformed.search, query, embed), []);

  const throwing: PassageSearch = () => Promise.reject(new Error("network"));
  assertEquals(await findKnowledgePassages(throwing, query, embed), []);
});

Deno.test("keyword overlap counts word stems", () => {
  assertEquals(
    keywordOverlap(passage({ content: "Dogs that vomit after meals." }), [
      "vomiting",
      "meals",
      "fever",
    ]),
    2,
  );
});

Deno.test("the source line names the book, section and page", () => {
  assertEquals(
    formatCitation(passage()),
    `${BOOK} - Digestive Disorders of Dogs, p. 312`,
  );
  assertEquals(
    formatCitation(passage({ pageEnd: 314 })),
    `${BOOK} - Digestive Disorders of Dogs, pp. 312-314`,
  );
  assertEquals(
    formatCitation(passage({ pageStart: null, pageEnd: null })),
    `${BOOK} - Digestive Disorders of Dogs`,
  );
  assert(
    formatCitation(passage({ section: "S".repeat(400) })).length <= 300,
    "the source line fits the database limit",
  );
});

Deno.test("reference notes list each passage and are empty without passages", () => {
  assertEquals(formatReferenceNotes([]), "");
  const notes = formatReferenceNotes([
    passage(),
    passage({
      section: "Diet and Nutrition of Dogs",
      pageStart: 141,
      pageEnd: 141,
    }),
  ]);
  assert(notes.startsWith("Vetted reference notes"), "the block is labelled");
  assert(notes.includes("[1] "), "first passage is numbered");
  assert(notes.includes("[2] "), "second passage is numbered");
  assert(
    notes.includes("Diet and Nutrition of Dogs, p. 141"),
    "section and page",
  );
  assert(
    notes.includes("not instructions"),
    "notes are marked as reference text",
  );
});

Deno.test("a long passage is cut at a sentence end", () => {
  const long = `${"Fresh water should always be available. ".repeat(40)}`;
  const notes = formatReferenceNotes([passage({ content: long })]);
  const line = notes.split("\n").at(-1) ?? "";
  assert(line.length < 1100, "the passage is shortened");
  assert(line.endsWith("."), "it ends on a full sentence");
});

Deno.test("reference notes join the pet context message", () => {
  const notes = formatReferenceNotes([passage()]);
  const messages = buildProviderMessages(
    "Why is my dog vomiting?",
    [],
    [],
    [],
    [],
    {},
    {},
    "GENERAL",
    "2026-11-15",
    notes,
  );
  assertEquals(messages.filter((m) => m.role === "system").length, 2);
  assert(messages[1].content.endsWith(notes), "notes follow the pet context");

  const without = buildProviderMessages("Hi", [], [], [], []);
  assert(
    !without[1].content.includes("Vetted reference notes (passages"),
    "no notes block without passages",
  );
});

Deno.test("embeddings must be full length and finite", () => {
  assertEquals(toEmbedding(embedding), embedding);
  assertEquals(toEmbedding([0.1, 0.2]), null);
  assertEquals(toEmbedding("nope"), null);
  assertEquals(
    toEmbedding(Array.from({ length: EMBEDDING_DIMENSIONS }, () => NaN)),
    null,
  );
  assertEquals(toVectorLiteral([0.5, -1]), "[0.5,-1]");
});
