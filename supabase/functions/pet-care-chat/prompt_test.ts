import assert from "node:assert/strict";
import { test } from "node:test";
import { buildProviderMessages } from "./prompt.ts";

test("general guidance does not inherit an earlier pet-specific topic", () => {
  const messages = buildProviderMessages(
    "How can I prepare for a first vet visit?",
    [],
    [],
    [
      { role: "USER", content: "Kobe had diarrhea yesterday" },
      { role: "ASSISTANT", content: "Monitor Kobe and speak with a vet." },
    ],
  );

  assert.match(messages[0].content, /Do not continue a prior topic/);
  assert.match(messages[1].content, /Current scope: General guidance/);
  assert.match(
    messages[1].content,
    /No pet profiles or health logs were selected/,
  );
  assert.equal(
    messages.at(-1)?.content,
    "How can I prepare for a first vet visit?",
  );
});

test("selected pets retain their own context", () => {
  const messages = buildProviderMessages(
    "How is Kobe doing?",
    [{
      id: "pet-1",
      species: "DOG",
      name: "Kobe",
      breed: "Beagle",
      sex: "Male",
      birthDateMillis: 1_700_000_000_000,
      weightKg: 12,
    }],
    [],
    [],
  );

  assert.match(
    messages[1].content,
    /Current scope: Only the selected pet profiles/,
  );
  assert.match(messages[1].content, /Name: Kobe/);
});
