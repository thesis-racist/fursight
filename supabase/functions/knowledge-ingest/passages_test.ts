import {
  embeddingInput,
  MAX_PASSAGES_PER_BATCH,
  readIngestBatch,
} from "./passages.ts";

function assertEquals<T>(actual: T, expected: T) {
  const a = JSON.stringify(actual);
  const e = JSON.stringify(expected);
  if (a !== e) throw new Error(`Expected ${e}, got ${a}`);
}

const BOOK = "Merck/Merial Manual for Pet Health (Home Edition)";
const CONTENT =
  "Diarrhea in dogs is often caused by a sudden change of diet or by eating spoiled food.";

const GENERAL_CONTENT =
  "Fresh water should always be available to every pet, especially in hot weather months.";

function passage(overrides: Record<string, unknown> = {}) {
  return {
    chapter: "Dogs",
    section: "Digestive Disorders of Dogs",
    pageStart: 312,
    pageEnd: 313,
    species: "dog",
    content: CONTENT,
    ...overrides,
  };
}

function errorOf(body: unknown): string | null {
  const result = readIngestBatch(body);
  return result.ok ? null : result.error;
}

Deno.test("a valid batch is cleaned up and accepted", () => {
  const result = readIngestBatch({
    sourceTitle: `  ${BOOK} `,
    passages: [
      passage({ content: `  ${CONTENT.replace(" ", "\n  ")}  ` }),
      { section: "General Care", content: GENERAL_CONTENT },
    ],
  });
  assertEquals(result, {
    ok: true,
    value: {
      sourceTitle: BOOK,
      passages: [
        {
          chapter: "Dogs",
          section: "Digestive Disorders of Dogs",
          pageStart: 312,
          pageEnd: 313,
          species: "DOG",
          content: CONTENT,
        },
        {
          chapter: null,
          section: "General Care",
          pageStart: null,
          pageEnd: null,
          species: "BOTH",
          content: GENERAL_CONTENT,
        },
      ],
    },
  });
});

Deno.test("a batch needs a title and passages", () => {
  assertEquals(errorOf(null), "Body must be a JSON object");
  assertEquals(
    errorOf({ passages: [passage()] }),
    "sourceTitle is required (1 to 200 characters)",
  );
  assertEquals(
    errorOf({ sourceTitle: BOOK, passages: [] }),
    "passages must be a non-empty list",
  );
  assertEquals(
    errorOf({
      sourceTitle: BOOK,
      passages: Array.from(
        { length: MAX_PASSAGES_PER_BATCH + 1 },
        () => passage(),
      ),
    }),
    `Send at most ${MAX_PASSAGES_PER_BATCH} passages per request`,
  );
});

Deno.test("each passage is checked", () => {
  const batch = (overrides: Record<string, unknown>) => ({
    sourceTitle: BOOK,
    passages: [passage(overrides)],
  });
  assertEquals(
    errorOf(batch({ section: " " })),
    "passages[0].section is required (1 to 200 characters)",
  );
  assertEquals(
    errorOf(batch({ content: "Too short." })),
    "passages[0].content must be 40 to 4000 characters",
  );
  assertEquals(
    errorOf(batch({ species: "BIRD" })),
    "passages[0].species must be DOG, CAT or BOTH",
  );
  assertEquals(
    errorOf(batch({ pageStart: 0 })),
    "passages[0] page numbers must be whole numbers from 1",
  );
  assertEquals(
    errorOf(batch({ pageStart: null, pageEnd: 5 })),
    "passages[0].pageEnd needs a pageStart",
  );
  assertEquals(
    errorOf(batch({ pageStart: 9, pageEnd: 5 })),
    "passages[0].pageEnd cannot be before pageStart",
  );
  assertEquals(
    errorOf(batch({ chapter: "" })),
    "passages[0].chapter must be 1 to 200 characters",
  );
});

Deno.test("a text repeated inside one batch is kept once, first occurrence wins", () => {
  const result = readIngestBatch({
    sourceTitle: BOOK,
    passages: [
      passage({ pageStart: 312, pageEnd: 312 }),
      passage({ section: "Other", pageStart: 400, pageEnd: 400 }),
      passage({ content: `${CONTENT} Second paragraph of this passage.` }),
    ],
  });
  if (!result.ok) throw new Error(result.error);
  assertEquals(
    result.value.passages.map((p) => [p.section, p.pageStart]),
    [
      ["Digestive Disorders of Dogs", 312],
      ["Digestive Disorders of Dogs", 312],
    ],
  );
});

Deno.test("a passage is embedded with its section title", () => {
  const result = readIngestBatch({ sourceTitle: BOOK, passages: [passage()] });
  if (!result.ok) throw new Error(result.error);
  assertEquals(
    embeddingInput(result.value.passages[0]),
    `Digestive Disorders of Dogs. ${CONTENT}`,
  );
});
