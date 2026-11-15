export type NamedPet = {
  id: string;
  name: string;
};

// Matches a pet's name only when it appears as a standalone token in the
// message, case-insensitively. Word boundaries prevent a pet named "Max"
// from matching "maximum". Names are escaped before being used in a regex
// so a name containing regex metacharacters is treated literally.
//
// Known, accepted tradeoff: a pet named after a common word (e.g. "Ginger")
// can be matched when that word is used generically. A false match only adds
// the owner's own pet context to the prompt — it never leaks another user's
// data — so this is safe.
export function matchPetNameIds(
  message: string,
  pets: NamedPet[],
): string[] {
  const normalizedMessage = message.toLowerCase();
  const matched = new Set<string>();

  for (const pet of pets) {
    const name = pet.name?.trim();

    if (!name) {
      continue;
    }

    const pattern = new RegExp(
      `(^|[^\\p{L}\\p{N}])${
        escapeRegExp(name.toLowerCase())
      }($|[^\\p{L}\\p{N}])`,
      "u",
    );

    if (pattern.test(normalizedMessage)) {
      matched.add(pet.id);
    }
  }

  return [...matched];
}

function escapeRegExp(value: string): string {
  return value.replace(/[.*+?^${}()|[\]\\]/g, "\\$&");
}
