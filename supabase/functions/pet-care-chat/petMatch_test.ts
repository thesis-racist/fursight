import assert from "node:assert/strict";
import { test } from "node:test";
import { matchPetNameIds } from "./petMatch.ts";

const pets = [
  { id: "pet-1", name: "Bella" },
  { id: "pet-2", name: "Max" },
  { id: "pet-3", name: "Mr. Whiskers" },
];

test("matches a pet name case-insensitively", () => {
  assert.deepEqual(
    matchPetNameIds("is BELLA's diarrhea normal?", pets),
    ["pet-1"],
  );
});

test("requires a whole-word match", () => {
  // "Max" must not match inside "maximum".
  assert.deepEqual(
    matchPetNameIds("what is the maximum food amount?", pets),
    [],
  );
});

test("matches multiple pets in one message", () => {
  assert.deepEqual(
    matchPetNameIds("Bella and Max are playing", pets).sort(),
    ["pet-1", "pet-2"],
  );
});

test("de-duplicates repeated mentions", () => {
  assert.deepEqual(
    matchPetNameIds("Max, Max, Max!", pets),
    ["pet-2"],
  );
});

test("matches names containing punctuation literally", () => {
  assert.deepEqual(
    matchPetNameIds("How is Mr. Whiskers doing?", pets),
    ["pet-3"],
  );
});

test("ignores blank names", () => {
  assert.deepEqual(
    matchPetNameIds("hello there", [{ id: "pet-x", name: "   " }]),
    [],
  );
});

test("returns empty when no pet is mentioned", () => {
  assert.deepEqual(
    matchPetNameIds("how often should I brush my dog's teeth?", pets),
    [],
  );
});
