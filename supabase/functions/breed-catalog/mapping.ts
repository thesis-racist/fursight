export function extractBreedNames(payload: unknown): string[] {
  if (!Array.isArray(payload)) {
    return [];
  }

  const names = payload
    .map(readBreedName)
    .filter((name): name is string => name !== null);

  return [...new Set(names)]
    .sort((left, right) => left.localeCompare(right));
}

export function extractBreedWeightRanges(
  payload: unknown,
): Record<string, { minimum_kg: number; maximum_kg: number }> {
  if (!Array.isArray(payload)) {
    return {};
  }

  return Object.fromEntries(
    payload.flatMap((value) => {
      if (!isRecord(value) || typeof value.name !== "string") {
        return [];
      }

      const weight = isRecord(value.weight) ? value.weight : null;
      const metric = weight && typeof weight.metric === "string"
        ? weight.metric
        : "";
      const match = metric.match(
        /^\s*(\d+(?:\.\d+)?)\s*[-–]\s*(\d+(?:\.\d+)?)\s*$/,
      );
      if (!match) {
        return [];
      }

      const minimumKg = Number(match[1]);
      const maximumKg = Number(match[2]);
      if (
        !Number.isFinite(minimumKg) || !Number.isFinite(maximumKg) ||
        maximumKg < minimumKg
      ) {
        return [];
      }

      return [[value.name.trim(), {
        minimum_kg: minimumKg,
        maximum_kg: maximumKg,
      }]];
    }),
  );
}

function readBreedName(value: unknown): string | null {
  if (!isRecord(value)) {
    return null;
  }

  const name = typeof value.name === "string" ? value.name.trim() : "";
  return name === "" ? null : name;
}

function isRecord(value: unknown): value is Record<string, unknown> {
  return typeof value === "object" && value !== null && !Array.isArray(value);
}
