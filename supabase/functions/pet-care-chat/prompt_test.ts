import assert from "node:assert/strict";
import { test } from "node:test";
import {
  buildProviderMessages,
  cleanReply,
  ensureHealthDisclaimer,
  formatCalendarDate,
  formatChatLogDate,
  formatReplyDates,
  HEALTH_DISCLAIMER,
  orderByAttention,
  type PetContext,
  SYSTEM_PROMPT,
  whatStandsOut,
} from "./prompt.ts";
import type { PetHealth } from "./healthState.ts";

const overviewPet = (
  id: string,
  name: string,
  species = "DOG",
): PetContext => ({
  id,
  species,
  name,
  breed: "Aspin",
  sex: "Male",
  birthDateMillis: Date.UTC(2022, 0, 1),
  weightKg: 10,
  vaccinated: true,
  reproductiveStatus: null,
});

const stateOf = (state: PetHealth["state"]): PetHealth => ({
  state,
  direction: "STEADY",
  driver: null,
  silentDays: 0,
  days: [],
});

test("overview lists every pet briefly, most in need of attention first", () => {
  const pets = [
    overviewPet("a", "Mochi"),
    overviewPet("b", "Cardo"),
    overviewPet("c", "Luna", "CAT"),
  ];
  const messages = buildProviderMessages(
    "How are my pets doing?",
    pets,
    [],
    [
      {
        petId: "b",
        recordType: "DIAGNOSIS",
        title: "Ear infection",
        occurredOn: "2026-11-01",
        providerName: "Clinic",
        nextDueOn: null,
        notes: "private note",
        status: "ONGOING",
      },
      {
        petId: "a",
        recordType: "VACCINATION",
        title: "Rabies booster",
        occurredOn: "2025-11-20",
        providerName: null,
        nextDueOn: "2026-11-20",
        notes: "",
      },
    ],
    [],
    { a: stateOf("STEADY"), b: stateOf("OBSERVE"), c: stateOf("QUIET") },
    {},
    "OVERVIEW",
  );
  const context = messages[1].content;
  assert.match(context, /Current scope: Household overview/);
  assert.match(context, /All 3 of their pets/);
  assert.match(context, /The owner's pets are exactly: Cardo, Luna, Mochi\./);
  // No household example answer: the live model copied its pets and symptoms word for word.
  assert.doesNotMatch(messages[0].content, /How are my pets doing\?\s*\(/);
  assert.match(context, /What stands out: ongoing diagnosis: Ear infection/);
  assert.ok(context.indexOf("Cardo") < context.indexOf("Luna"));
  assert.ok(context.indexOf("Luna") < context.indexOf("Mochi"));
  assert.match(
    context,
    /Ongoing illness or medication: Ear infection \(diagnosis\)/,
  );
  assert.match(context, /Next care dates: Rabies booster on 2026-11-20/);
  assert.doesNotMatch(context, /private note/);
  assert.doesNotMatch(context, /Authenticated recent logs/);
});

test("whatStandsOut reports real reasons in plain words", () => {
  const record = (
    title: string,
    nextDueOn: string | null,
    status: string | null = null,
  ) => ({
    petId: "a",
    recordType: "VACCINATION",
    title,
    occurredOn: "2026-01-01",
    providerName: null,
    nextDueOn,
    notes: "",
    status,
  });
  const today = "2026-11-12";
  assert.equal(
    whatStandsOut({ ...stateOf("OBSERVE"), driver: "STOOL" }, [
      record("VAcc", today),
    ], today),
    "stool has been off in recent daily checks; VAcc is due today",
  );
  assert.equal(
    whatStandsOut({ ...stateOf("QUIET"), silentDays: 4 }, [
      record("Rabies", "2026-11-01"),
    ], today),
    "no daily checks for 4 days; Rabies is overdue (was due 2026-11-01)",
  );
  assert.equal(
    whatStandsOut(stateOf("STEADY"), [record("Later", "2027-01-01")], today),
    "Nothing stands out",
  );
});

test("naming a pet keeps the focused context", () => {
  const messages = buildProviderMessages(
    "How is Cardo?",
    [overviewPet("b", "Cardo")],
    [],
    [],
    [],
    { b: stateOf("OBSERVE") },
  );
  assert.match(messages[1].content, /Current scope: The pet profiles below/);
  assert.match(messages[1].content, /Authenticated recent logs/);
});

test("orderByAttention puts urgent pets first and unknown states last", () => {
  const ordered = orderByAttention(
    [{ id: "x" }, { id: "y" }, { id: "z" }, { id: "w" }],
    { x: stateOf("THRIVING"), y: stateOf("URGENT"), w: stateOf("DRIFTING") },
  );
  assert.deepEqual(ordered.map((pet) => pet.id), ["y", "w", "x", "z"]);
});

test("general guidance does not inherit an earlier pet-specific topic", () => {
  const messages = buildProviderMessages(
    "How can I prepare for a first vet visit?",
    [],
    [],
    [],
    [
      { role: "USER", content: "Kobe had diarrhea yesterday" },
      { role: "ASSISTANT", content: "Monitor Kobe and speak with a vet." },
    ],
  );

  assert.match(
    messages[0].content,
    /Treat a standalone question as a new topic/,
  );
  assert.match(messages[1].content, /Current scope: General guidance/);
  assert.match(
    messages[1].content,
    /No pet profiles or health logs are available/,
  );
  assert.equal(
    messages.at(-1)?.content,
    "How can I prepare for a first vet visit?",
  );
});

test("selected pets retain their own context", () => {
  const messages = buildProviderMessages(
    "How is Kobe doing?",
    [kobe()],
    [],
    [],
    [],
  );

  assert.match(
    messages[1].content,
    /Current scope: The pet profiles below/,
  );
  assert.match(messages[1].content, /Name: Kobe/);
});

test("pet profile includes reproductive status and vaccination flag", () => {
  const messages = buildProviderMessages(
    "How is Kobe doing?",
    [kobe({ reproductiveStatus: "NEUTERED", vaccinated: true })],
    [],
    [],
    [],
  );

  assert.match(messages[1].content, /Reproductive status: Neutered/);
  assert.match(messages[1].content, /Vaccinated \(profile flag\): Yes/);
});

test("unknown reproductive status is not inferred", () => {
  const messages = buildProviderMessages(
    "How is Kobe doing?",
    [kobe({ reproductiveStatus: null })],
    [],
    [],
    [],
  );

  assert.match(messages[1].content, /Reproductive status: Unknown/);
});

test("vaccination and deworming records are included per pet", () => {
  const messages = buildProviderMessages(
    "Is Kobe's deworming up to date?",
    [kobe()],
    [],
    [
      {
        petId: "pet-1",
        recordType: "DEWORMING",
        title: "Drontal",
        occurredOn: "2026-10-01",
        providerName: "Happy Paws Clinic",
        nextDueOn: "2027-01-01",
        notes: "Well tolerated",
      },
    ],
    [],
  );

  assert.match(messages[1].content, /Medical records/);
  assert.match(messages[1].content, /Type: DEWORMING/);
  assert.match(messages[1].content, /Title: Drontal/);
  assert.match(messages[1].content, /Next due: 2027-01-01/);
});

test("non-vaccination medical records are included", () => {
  const messages = buildProviderMessages(
    "What happened at Kobe's last vet visit?",
    [kobe()],
    [],
    [
      {
        petId: "pet-1",
        recordType: "VET_VISIT",
        title: "Annual checkup",
        occurredOn: "2026-09-15",
        providerName: "Happy Paws Clinic",
        nextDueOn: null,
        notes: "Healthy, mild tartar noted",
      },
    ],
    [],
  );

  assert.match(messages[1].content, /Type: VET_VISIT/);
  assert.match(messages[1].content, /Annual checkup/);
});

test("pets without records state none on file", () => {
  const messages = buildProviderMessages(
    "How is Kobe doing?",
    [kobe()],
    [],
    [],
    [],
  );

  assert.match(
    messages[1].content,
    /Medical records: No records on file\./,
  );
});

test("logs reference the pet by name label", () => {
  const messages = buildProviderMessages(
    "How is Kobe doing?",
    [kobe()],
    [
      {
        petId: "pet-1",
        loggedOn: "2026-11-08",
        type: "STOOL",
        categoryCode: "DIARRHEA",
        numericValue: null,
        unit: null,
        note: "Loose stool this morning",
      },
    ],
    [],
    [],
  );

  assert.match(messages[1].content, /Pet: Pet 1 \(Kobe\)/);
  assert.match(messages[1].content, /Loose stool this morning/);
});

function kobe(overrides: Partial<PetContext> = {}): PetContext {
  return {
    id: "pet-1",
    species: "DOG",
    name: "Kobe",
    breed: "Beagle",
    sex: "Male",
    birthDateMillis: 1_700_000_000_000,
    weightKg: 12,
    vaccinated: false,
    reproductiveStatus: null,
    ...overrides,
  };
}

test("each pet carries its health state line and the prompt explains it", () => {
  const messages = buildProviderMessages(
    "How is Kobe doing?",
    [kobe()],
    [],
    [],
    [],
    {
      "pet-1": {
        state: "DRIFTING",
        direction: "FALLING",
        driver: "APPETITE",
        silentDays: 0,
        days: [
          "A",
          "L",
          "G",
          "G",
          "G",
          "G",
          "G",
          "G",
          "G",
          "G",
          "G",
          "G",
          "G",
          "G",
        ],
      },
    },
  );

  assert.match(
    messages[0].content,
    /when a specific serious, worsening, or recurrent concern warrants it/,
  );
  assert.match(
    messages[1].content,
    /Care summary: Drifting\. Recent check-ins have become less reassuring/,
  );
  assert.match(messages[1].content, /The check to follow is eating/);
  assert.doesNotMatch(
    messages[1].content,
    /Direction:|Main driver:|ALGGGGGGGGGGGG/,
  );
});

test("a pet without a computed state says so instead of guessing", () => {
  const messages = buildProviderMessages(
    "How is Kobe doing?",
    [kobe()],
    [],
    [],
    [],
  );

  assert.match(
    messages[1].content,
    /Recent health information is not available/,
  );
});

test("the prompt keeps the answer conversational and focused on the current question", () => {
  const messages = buildProviderMessages(
    "How is Kobe doing?",
    [kobe()],
    [],
    [],
    [],
  );

  assert.match(
    messages[0].content,
    /answer their latest question directly/,
  );
  assert.match(messages[0].content, /two to four short sentences/);
  assert.match(
    messages[0].content,
    /Talk to the owner in warm, plain language/,
  );
  assert.doesNotMatch(messages[0].content, /(?:Question|Answer):|\bKobe\b/);
});

test("the prompt tells the AI to describe states in plain words", () => {
  const messages = buildProviderMessages("How is Kobe?", [kobe()], [], [], []);

  assert.match(messages[0].content, /Leave raw state labels/);
  assert.match(
    messages[0].content,
    /A quiet record means recent information is limited/,
  );
});

test("an invented follow-up question copied from the examples is removed", () => {
  const raw =
    "Snowie looks to be doing well.\n\n- Keep meals regular.\nSee a vet if she stops eating.\n\nQuestion: How can I make my cat more active?\nAnswer: Short bursts of play.";

  assert.equal(
    cleanReply(raw),
    "Snowie looks to be doing well.\n\n- Keep meals regular.\nSee a vet if she stops eating.",
  );
});

test("a leading Answer label is dropped and a normal reply is untouched", () => {
  assert.equal(cleanReply("Answer: Keep her hydrated."), "Keep her hydrated.");
  assert.equal(cleanReply("Assistant: I can help.\nUser: How?"), "I can help.");
  assert.equal(
    cleanReply("I can help.\nHow long has it been happening?"),
    "I can help.\nHow long has it been happening?",
  );
  assert.equal(cleanReply("Keep her hydrated."), "Keep her hydrated.");
  assert.equal(cleanReply("  "), "");
});

test("shared special conditions reach the pet's context with the avoid list", () => {
  const messages = buildProviderMessages(
    "What treats can I give Kobe?",
    [kobe()],
    [],
    [],
    [],
    {},
    {
      "pet-1": [{
        category: "ALLERGY",
        name: "Chicken allergy",
        severity: "SEVERE",
        avoid: "chicken, chicken broth",
      }],
    },
  );

  assert.match(
    messages[0].content,
    /Never suggest a food, treat, product or activity that conflicts/,
  );
  assert.match(
    messages[1].content,
    /Special conditions \(shared by the owner\): Chicken allergy \(allergy, severe\) avoid: chicken, chicken broth/,
  );
});

test("a pet without shared conditions says so", () => {
  const messages = buildProviderMessages("Hi", [kobe()], [], [], []);

  assert.match(messages[1].content, /Special conditions: None shared\./);
});

test("whatStandsOut names the current concern in owner words", () => {
  const today = "2026-11-13";
  assert.equal(
    whatStandsOut(
      {
        ...stateOf("OBSERVE"),
        driver: "STOOL",
        concern: {
          type: "STOOL",
          code: "DIARRHEA",
          loggedOn: today,
          repeated: false,
          urgent: false,
        },
      },
      [],
      today,
    ),
    "diarrhea, logged today",
  );
  assert.equal(
    whatStandsOut(
      {
        ...stateOf("URGENT"),
        concern: {
          type: "ENERGY",
          code: "LETHARGIC",
          loggedOn: "2026-11-12",
          repeated: true,
          urgent: true,
        },
      },
      [],
      today,
    ),
    "seemed tired on more than one day (latest yesterday) (needs immediate veterinary care)",
  );
});

test("orderByAttention puts Recovering before Quiet, as the carousel does", () => {
  const ordered = orderByAttention(
    [{ id: "q" }, { id: "r" }],
    { q: stateOf("QUIET"), r: stateOf("RECOVERING") },
  );
  assert.deepEqual(ordered.map((pet) => pet.id), ["r", "q"]);
});

test("focused logs carry owner words instead of raw codes", () => {
  const messages = buildProviderMessages(
    "How is Cardo?",
    [overviewPet("b", "Cardo")],
    [{
      petId: "b",
      loggedOn: "2026-11-13",
      type: "ENERGY",
      categoryCode: "ANXIETY",
      numericValue: null,
      unit: null,
      note: "",
    }],
    [],
    [],
  );
  assert.match(messages[1].content, /Category: anxious/);
  assert.doesNotMatch(messages[1].content, /Category: ANXIETY/);
});

test("health answers always end with the not-a-diagnosis line, once", () => {
  assert.equal(
    HEALTH_DISCLAIMER,
    "This is a general information, not a diagnosis",
  );
  const added = ensureHealthDisclaimer(
    "Cassie's appetite has dropped. Book a vet visit soon.",
    "Is Cassie okay?",
  );
  assert.equal(
    added,
    "Cassie's appetite has dropped. Book a vet visit soon.\n\n" +
      HEALTH_DISCLAIMER,
  );
  assert.equal(
    ensureHealthDisclaimer(added, "Is Cassie okay?"),
    added,
  );
});

test("health note replaces a model's disclaimer and follows the answer", () => {
  const reply = "You marked Sunny as anxious. The note records one check-in.";
  for (
    const sample of [
      `${reply} This is general information, not a diagnosis.`,
      `**Note: This is general information and not a medical diagnosis.**\n\n${reply}`,
      `${reply}\n\nThis is a general information, not a diagnosis`,
    ]
  ) {
    assert.equal(
      ensureHealthDisclaimer(sample, "What did I log?"),
      `${reply}\n\n${HEALTH_DISCLAIMER}`,
    );
  }
  const modelIndependentSummary = "You marked Sunny as quiet.";
  assert.equal(
    ensureHealthDisclaimer(modelIndependentSummary, "What did I log?", true),
    `${modelIndependentSummary}\n\n${HEALTH_DISCLAIMER}`,
  );
});

test("a mild check-in can receive a disclaimer without adding a vet referral", () => {
  const reply = "Log the next stool check and note any changes.";
  const normalized = ensureHealthDisclaimer(
    reply,
    "What should I log for recovery?",
  );
  assert.equal(
    normalized,
    reply + "\n\nThis is a general information, not a diagnosis",
  );
  assert.doesNotMatch(normalized, /\bvet(?:erinary|erinarian)?\b/i);
  const urgent = "Seek immediate veterinary care.";
  assert.ok(
    ensureHealthDisclaimer(urgent, "Is this urgent?").startsWith(urgent),
  );
});

test("removes the generic referral beside a model disclaimer and keeps a specific alert", () => {
  const previousFooter =
    "This is general information, not a diagnosis. Each pet’s situation is unique, so it’s always good to consult with your veterinarian for personalized care.";
  const observation = "Maya was marked as anxious. Log her next energy check.";
  assert.equal(
    ensureHealthDisclaimer(
      `${observation}\n\n${previousFooter}`,
      "What did I log?",
    ),
    `${observation}\n\n${HEALTH_DISCLAIMER}`,
  );
  const alert =
    "Seek immediate veterinary care for the reported breathing trouble.";
  assert.equal(
    ensureHealthDisclaimer(`${alert}\n\n${previousFooter}`, "Is this urgent?"),
    `${alert}\n\n${HEALTH_DISCLAIMER}`,
  );
});

test("care plan context appears only for the correct pet in focused chat", () => {
  const current = kobe();
  const other = kobe({ id: "other", name: "Daisy" });
  const today = "2026-11-19";
  const plans = {
    [current.id]: {
      startedOn: "2026-11-17",
      trackedCheck: "STOOL" as const,
      lastFollowUp: { date: today, observation: "normal stool" },
    },
  };
  const focused = buildProviderMessages(
    "What should I check next?",
    [current, other],
    [],
    [],
    [],
    {},
    {},
    "FOCUSED",
    today,
    "",
    plans,
  );
  assert.match(
    focused[1].content,
    /Name: Kobe[\s\S]*Active Furi care plan: tracks stool, started 2026-11-17\. Latest linked check: normal stool on 2026-11-19\.[\s\S]*Name: Daisy/,
  );
  assert.equal(focused[1].content.match(/Active Furi care plan/g)?.length, 1);
  const overview = buildProviderMessages(
    "How are my pets?",
    [current, other],
    [],
    [],
    [],
    {},
    {},
    "OVERVIEW",
    today,
    "",
    plans,
  );
  assert.doesNotMatch(
    overview[1].content,
    /Active Furi care plan|Latest linked check/,
  );
});

test("everyday care answers get no disclaimer", () => {
  const reply = "Brush a long-haired cat a few times a week.";
  assert.equal(
    ensureHealthDisclaimer(reply, "How often should I brush my cat?"),
    reply,
  );
});

test("the prompt asks for the exact symptom words", () => {
  assert.match(SYSTEM_PROMPT, /keep "loose stool" distinct from diarrhea/);
  assert.match(
    SYSTEM_PROMPT,
    /describe a check marked anxious as a recorded observation/,
  );
  assert.match(
    SYSTEM_PROMPT,
    /an isolated anxious or quiet entry need no unsolicited vet referral/,
  );
  assert.match(SYSTEM_PROMPT, /direct the owner to FurSight's Vets feature/);
  assert.match(
    SYSTEM_PROMPT,
    /Never make up a clinic or recommend another app/,
  );
});

test("chat dates follow the owner’s date and avoid repeating relative words", () => {
  const today = "2026-11-20";
  assert.equal(formatChatLogDate(today, today), "Today November 20, 2026");
  assert.equal(
    formatChatLogDate("2026-11-19", today),
    "Yesterday November 19, 2026",
  );
  assert.equal(formatChatLogDate("2026-11-18", today), "November 18, 2026");
  assert.equal(
    formatChatLogDate("2025-12-31", "2026-01-01"),
    "Yesterday December 31, 2025",
  );
  assert.equal(formatCalendarDate("2026-02-31"), "2026-02-31");
  assert.equal(
    formatReplyDates(
      "2026-11-19: anxious. Yesterday (2026-11-19) it was recorded on 2026-11-19.",
      today,
    ),
    "Yesterday November 19, 2026: anxious. Yesterday (November 19, 2026) it was recorded on November 19, 2026.",
  );

  const dog = kobe();
  const messages = buildProviderMessages(
    "What did I record?",
    [dog],
    [{
      petId: dog.id,
      loggedOn: "2026-11-19",
      type: "STOOL",
      categoryCode: "SOFT",
      numericValue: null,
      unit: null,
      note: "",
    }],
    [],
    [],
    {},
    {},
    "FOCUSED",
    today,
  );
  assert.match(
    messages[1].content,
    /Owner's local date: Today November 20, 2026/,
  );
  assert.match(
    messages[1].content,
    /Date: Yesterday November 19, 2026.*Category: soft stool/,
  );
});

test("chat removes copied diagnostic fields while preserving care guidance", () => {
  const raw =
    "Keep meals regular.\n\nAlso from the Care Passport:\n- Needs a closer look | Direction: steady | Main driver: none\n- Active Furi care plan: tracks appetite.\n\nCall the clinic if a new urgent sign appears.";
  const clean = cleanReply(raw);
  assert.doesNotMatch(clean, /Direction:|Main driver:|\|/);
  assert.match(clean, /Keep meals regular/);
  assert.match(clean, /recent checks still need follow-up/);
  assert.match(clean, /Active Furi care plan/);
  assert.match(clean, /Call the clinic/);
  assert.equal(cleanReply("Main driver: none"), "");
});
