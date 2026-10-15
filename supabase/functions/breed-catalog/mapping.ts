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
