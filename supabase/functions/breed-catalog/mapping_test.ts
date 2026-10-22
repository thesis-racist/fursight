import { extractBreedNames, extractBreedWeightRanges } from "./mapping.ts";

Deno.test("extracts sorted breed names from provider payloads", () => {
  const names = extractBreedNames([
    {
      id: "1",
      name: "Scottish Fold",
      description: "Medium-sized, round-bodied cat",
    },
    { id: "2", name: "Siamese", temperament: "Social, Vocal" },
    { id: "3", name: "Abyssinian" },
  ]);

  if (
    names.length !== 3 ||
    names[0] !== "Abyssinian" ||
    names[1] !== "Scottish Fold" ||
    names[2] !== "Siamese"
  ) {
    throw new Error("Breed names were not mapped and sorted correctly");
  }
});

Deno.test("trims, deduplicates, and discards unusable breed names", () => {
  const names = extractBreedNames([
    { name: "  Siamese  " },
    { name: "Siamese" },
    { name: "   " },
    { name: "" },
    { name: 42 },
    {},
    "not-an-object",
    null,
  ]);

  if (names.length !== 1 || names[0] !== "Siamese") {
    throw new Error(
      "Duplicate, blank, and non-string breed names were not handled correctly",
    );
  }
});

Deno.test("returns an empty list for non-array provider payloads", () => {
  const rateLimited = extractBreedNames({ message: "rate limited" });
  const missing = extractBreedNames(null);

  if (rateLimited.length !== 0 || missing.length !== 0) {
    throw new Error("Non-array provider payloads were not mapped to no breeds");
  }
});

Deno.test("extracts valid metric weight ranges by breed name", () => {
  const ranges = extractBreedWeightRanges([
    { name: "Beagle", weight: { metric: "9 - 14" } },
    { name: "Maine Coon", weight: { metric: "4.5 – 11" } },
    { name: "Missing range", weight: { metric: "" } },
    { name: "Invalid range", weight: { metric: "12 - 8" } },
  ]);

  if (
    ranges.Beagle?.minimum_kg !== 9 ||
    ranges.Beagle?.maximum_kg !== 14 ||
    ranges["Maine Coon"]?.minimum_kg !== 4.5 ||
    ranges["Maine Coon"]?.maximum_kg !== 11 ||
    Object.keys(ranges).length !== 2
  ) {
    throw new Error("Breed weight ranges were not parsed correctly");
  }
});
