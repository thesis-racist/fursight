import assert from "node:assert/strict";
import {
  assessmentForHealth,
  assessmentMessages,
  deterministicAssessment,
  fallbackPetUpdate,
  parseAssessment,
} from "./assessment.ts";
import { type CheckRow, computePetHealth } from "./healthState.ts";
import { buildProviderMessages, type PetContext } from "./prompt.ts";
import { readChatRequest } from "./request.ts";

const today = "2026-11-19";
const dog: PetContext = {
  id: "dog",
  name: "Daisy",
  species: "DOG",
  vaccinated: true,
  breed: "Mixed",
  sex: "Female",
  birthDateMillis: 0,
  reproductiveStatus: null,
  weightKg: null,
};
const stool = (loggedOn: string, categoryCode: string): CheckRow => ({
  petId: dog.id,
  loggedOn,
  type: "STOOL",
  categoryCode,
  createdAt: loggedOn,
});

const PET_ID = "ee7c7bac-04e2-4eaa-b4b4-c53dd59c5697";
const reply = {
  status: "FOR_MONITORING",
  observation: "Appetite was lower in the last check-in.",
  nextStep: "Log appetite again at the next meal.",
};

Deno.test("accepts the specified AI result and rejects free text or invented statuses", () => {
  assert.deepEqual(parseAssessment(JSON.stringify(reply), true), reply);
  assert.equal(parseAssessment("Healthy", true), null);
  assert.equal(
    parseAssessment(JSON.stringify({ ...reply, status: "HEALTHY" }), true),
    null,
  );
  assert.equal(
    parseAssessment(JSON.stringify({ ...reply, nextStep: "" }), true),
    null,
  );
});

Deno.test("avoids a reassuring result without observations and provides an urgent action", () => {
  const empty = { ...reply, status: "NO_CONCERNS_REPORTED" };
  assert.equal(
    parseAssessment(JSON.stringify(empty), false)?.status,
    "NOT_ENOUGH_INFORMATION",
  );
  assert.equal(
    parseAssessment(JSON.stringify({ ...reply, status: "URGENT" }), true)
      ?.nextStep,
    "Seek immediate veterinary care.",
  );
});

Deno.test("keeps urgent care ahead of a reassuring model answer", () => {
  const health = computePetHealth(dog, [
    stool("2026-11-18", "BLOOD_PRESENT"),
    stool(today, "NORMAL"),
  ], today);
  const assessment = assessmentForHealth(JSON.stringify(reply), health, today);
  assert.equal(assessment?.status, "URGENT");
  assert.equal(assessment.nextStep, "Seek immediate veterinary care.");
  assert.notEqual(assessment.observation, reply.observation);
});

Deno.test("recovery evidence and recommendations are based on the same dated observations", () => {
  const health = computePetHealth(dog, [
    stool("2026-11-16", "BLOOD_PRESENT"),
    stool("2026-11-17", "NORMAL"),
    stool("2026-11-18", "NORMAL"),
    stool(today, "NORMAL"),
  ], today);
  assert.equal(health.state, "RECOVERING");
  const nextStep = "Visit the nearest veterinarian as a precaution.";
  const assessment = assessmentForHealth(
    JSON.stringify({ ...reply, nextStep }),
    health,
    today,
  );
  assert.match(
    assessment?.evidence ?? "",
    /blood in stool logged on 2026-11-16.*normal stool on 2026-11-19/,
  );
  assert.equal(
    assessment?.nextStep,
    "Keep fresh water available and log the next stool check so you can compare any changes.",
  );
  const focused = buildProviderMessages(
    "How is Daisy doing?",
    [dog],
    [],
    [],
    [],
    { [dog.id]: health },
  );
  assert.ok(
    focused[1].content.includes(assessment?.evidence ?? "missing evidence"),
  );
  const overview = buildProviderMessages(
    "How are my pets doing?",
    [dog],
    [],
    [],
    [],
    { [dog.id]: health },
    {},
    "OVERVIEW",
  );
  assert.doesNotMatch(overview[1].content, /Dated concern and follow-up/);
  const messages = assessmentMessages(
    "Dated observations",
    today,
    "Vetted reference notes",
  );
  assert.match(messages[0].content, /A gap in logs is unknown/);
  assert.match(messages[1].content, /Vetted reference notes/);
});

Deno.test("a logged nonurgent concern turns an unsupported urgent reply into a matching check-in", () => {
  const health = computePetHealth(dog, [stool(today, "LOOSE")], today);
  assert.equal(health.state, "OBSERVE");
  const assessment = assessmentForHealth(
    JSON.stringify({
      ...reply,
      status: "URGENT",
      observation: "The stool is normal.",
      nextStep: "Take the pet to the nearest vet.",
    }),
    health,
    today,
  );
  assert.equal(assessment?.status, "FOR_MONITORING");
  assert.match(assessment?.observation ?? "", /loose stool/);
  assert.equal(
    assessment?.nextStep,
    "Keep fresh water available and log the next stool check so you can compare any changes.",
  );

  const contradictoryReferral = {
    ...reply,
    status: "NEEDS_ATTENTION",
    nextStep: "Contact your vet about the recurring concern.",
  };
  assert.equal(
    assessmentForHealth(JSON.stringify(contradictoryReferral), health, today)
      ?.status,
    "FOR_MONITORING",
  );
});

Deno.test("a recurring sign and a silent period are represented separately", () => {
  const history = [
    stool("2026-11-11", "DIARRHEA"),
    stool("2026-11-13", "NORMAL"),
    stool("2026-11-14", "DIARRHEA"),
  ];
  const active = computePetHealth(dog, history, "2026-11-15");
  const assessment = assessmentForHealth(
    JSON.stringify(reply),
    active,
    "2026-11-15",
  );
  assert.match(
    assessment?.evidence ?? "",
    /after an earlier normal check.*no later check/,
  );
  assert.equal(assessment?.status, "NEEDS_ATTENTION");
  assert.match(assessment.nextStep, /veterinarian about the recurring stool/);
  const quiet = computePetHealth(dog, history, today);
  assert.equal(
    assessmentForHealth(JSON.stringify(reply), quiet, today)?.status,
    "NOT_ENOUGH_INFORMATION",
  );
});

Deno.test("the outage fallback keeps one check and does not guess from missing follow-ups", () => {
  const health = computePetHealth(dog, [stool("2026-11-16", "LOOSE")], today);
  const assessment = deterministicAssessment(health, today);
  assert.equal(assessment.fallback, true);
  assert.match(assessment.observation, /loose stool.*no later check/);
  assert.equal(
    assessment.nextStep,
    "Keep fresh water available and log the next stool check so you can compare any changes.",
  );

  const quiet = deterministicAssessment(undefined, today, {
    startedOn: "2026-11-13",
    trackedCheck: "APPETITE",
  });
  assert.equal(quiet.status, "NOT_ENOUGH_INFORMATION");
  assert.match(quiet.observation, /aren’t enough recent daily checks/);
  assert.match(quiet.nextStep, /next regular meal/);
});

Deno.test("the outage fallback describes recovery using a dated result and keeps urgent care exact", () => {
  const health = computePetHealth(dog, [
    stool("2026-11-16", "BLOOD_PRESENT"),
    stool("2026-11-17", "NORMAL"),
    stool("2026-11-18", "NORMAL"),
    stool(today, "NORMAL"),
  ], today);
  const recovery = deterministicAssessment(health, today);
  assert.equal(recovery.status, "FOR_MONITORING");
  assert.match(
    recovery.observation,
    /2026-11-19.*normal stool.*blood in stool.*2026-11-16/,
  );
  assert.match(recovery.nextStep, /next stool check/);

  const urgent = deterministicAssessment(
    computePetHealth(dog, [stool(today, "BLOOD_PRESENT")], today),
    today,
  );
  assert.equal(urgent.status, "URGENT");
  assert.equal(urgent.nextStep, "Seek immediate veterinary care.");
  assert.equal(urgent.fallback, undefined);
});

Deno.test("a routine model answer with unsupported health and supplement claims uses fallback", () => {
  const health = computePetHealth(dog, [stool(today, "NORMAL")], today);
  const routineReply = JSON.stringify({
    status: "NO_CONCERNS_REPORTED",
    observation: "The pet has no medical problems at all.",
    nextStep: "Give them a new supplement.",
    nextCheck: "STOOL",
  });
  const assessment = assessmentForHealth(routineReply, health, today);
  assert.equal(assessment?.status, "NO_CONCERNS_REPORTED");
  assert.equal(assessment.fallback, true);
  assert.equal(
    assessment.nextStep,
    "Keep your pet’s usual care routine steady and log appetite, stool, and energy today.",
  );
  assert.match(assessment.observation, /recent daily checks/);

  const withPlan = assessmentForHealth(routineReply, health, today, {
    startedOn: "2026-11-17",
    trackedCheck: "ENERGY",
  });
  assert.match(withPlan?.nextStep ?? "", /Log follow-up.*energy/);
});

Deno.test("routine and sparse-record recommendations can use valid model wording", () => {
  const normal = computePetHealth(dog, [stool(today, "NORMAL")], today);
  const routine = {
    status: "NO_CONCERNS_REPORTED",
    observation: "Daisy’s latest check recorded normal stool.",
    nextStep: "Keep her usual routine and log her next stool check.",
    nextCheck: "STOOL",
  };
  const result = assessmentForHealth(
    JSON.stringify(routine),
    normal,
    today,
    undefined,
    "normal stool",
  );
  assert.equal(result?.observation, routine.observation);
  assert.equal(result?.nextStep, routine.nextStep);
  assert.equal(result?.fallback, undefined);
  const unknown = {
    status: "NOT_ENOUGH_INFORMATION",
    observation: "I need another check to understand how Daisy is doing today.",
    nextStep:
      "Keep her usual routine and record how much she eats at her next meal.",
    nextCheck: "APPETITE",
  };
  const quiet = computePetHealth(dog, [], today);
  assert.equal(
    assessmentForHealth(JSON.stringify(unknown), quiet, today)?.nextStep,
    unknown.nextStep,
  );
});

Deno.test("valid model recommendations retain their own observation and practical care action", () => {
  const health = computePetHealth(dog, [stool(today, "LOOSE")], today);
  const proposed = {
    status: "FOR_MONITORING",
    observation:
      "Daisy’s latest check recorded loose stool. The next check will help show whether it changes.",
    nextStep:
      "Keep fresh water within reach and record her next stool check for comparison.",
    nextCheck: "STOOL",
  };
  const result = assessmentForHealth(JSON.stringify(proposed), health, today);
  assert.equal(result?.observation, proposed.observation);
  assert.equal(result?.nextStep, proposed.nextStep);
  assert.equal(result?.nextCheck, "STOOL");
  assert.equal(result?.fallback, undefined);
});

Deno.test("a log-only action is repaired while the model observation is preserved", () => {
  const health = computePetHealth(dog, [stool(today, "LOOSE")], today);
  const proposed = {
    status: "FOR_MONITORING",
    observation: "Daisy’s check recorded loose stool.",
    nextStep: "Log the next stool check.",
    nextCheck: "STOOL",
  };
  const result = assessmentForHealth(JSON.stringify(proposed), health, today);
  assert.equal(result?.origin, "MODEL_WITH_SAFETY");
  assert.equal(result?.observation, proposed.observation);
  assert.equal(result?.modelStatus, proposed.status);
  assert.match(result?.nextStep ?? "", /fresh water/);
  assert.match(result?.nextStep ?? "", /next stool check/);
});

Deno.test("a conflicting action is repaired while the model observation is preserved", () => {
  const health = computePetHealth(dog, [stool(today, "NORMAL")], today);
  const proposed = {
    status: "NO_CONCERNS_REPORTED",
    observation: "Recent checks show no current concern.",
    nextStep: "Record the next stool check.",
    nextCheck: "STOOL",
  };
  const result = assessmentForHealth(JSON.stringify(proposed), health, today, {
    startedOn: today,
    trackedCheck: "ENERGY",
  });
  assert.equal(result?.origin, "MODEL_WITH_SAFETY");
  assert.equal(result?.observation, proposed.observation);
  assert.equal(result?.modelStatus, proposed.status);
  assert.match(result?.nextStep ?? "", /Log follow-up.*energy/);
});

Deno.test("invented symptoms, medication actions and dates never reach the recommendation card", () => {
  const health = computePetHealth(dog, [stool(today, "LOOSE")], today);
  const valid = {
    status: "FOR_MONITORING",
    observation: "Daisy’s check recorded loose stool.",
    nextStep: "Record her next stool check.",
    nextCheck: "STOOL",
  };
  for (
    const proposed of [
      { ...valid, observation: "Daisy has loose stool and seizures." },
      { ...valid, observation: "Loose stool was recorded on 2025-01-01." },
      {
        ...valid,
        nextStep: "Give 5 mg of medicine and log the next stool check.",
      },
      { ...valid, observation: "Daisy is completely healthy." },
    ]
  ) {
    const checked = assessmentForHealth(
      JSON.stringify(proposed),
      health,
      today,
    );
    assert.notEqual(checked?.origin, "MODEL");
    assert.doesNotMatch(
      `${checked?.observation} ${checked?.nextStep}`,
      /seizures|2025-01-01|5 mg|completely healthy/,
    );
    assert.match(checked?.nextStep ?? "", /fresh water/);
  }
});

Deno.test("chat outage uses the checks only for explicit pet updates and tracking questions", () => {
  const health = computePetHealth(dog, [stool(today, "LOOSE")], today);
  for (
    const question of [
      "Hi Furi, how is Daisy doing today?",
      "What should I track next?",
      "How is Daisy's recovery going?",
    ]
  ) {
    const reply = fallbackPetUpdate(question, "Daisy", health, today);
    assert.match(reply ?? "", /loose stool.*next stool check/);
  }
  for (
    const question of [
      "What should I feed Daisy?",
      "How is Daisy supposed to get rid of fleas?",
      "What should I track for Daisy's vomiting?",
      "How is Luna doing?",
      "What should I do?",
    ]
  ) {
    assert.equal(fallbackPetUpdate(question, "Daisy", health, today), null);
  }
});

Deno.test("assessment requests must select exactly one pet and exclude chat history", async () => {
  const request = (body: Record<string, unknown>) =>
    new Request("http://localhost/pet-care-chat/assessment", {
      method: "POST",
      body: JSON.stringify(body),
    });
  const valid = await readChatRequest(
    request({ selectedPetIds: [PET_ID] }),
    true,
  );
  assert.ok(valid.ok);
  assert.deepEqual(valid.value.selectedPetIds, [PET_ID]);
  assert.equal(valid.value.persistHistory, false);
  assert.equal((await readChatRequest(request({}), true)).ok, false);
  assert.equal(
    (await readChatRequest(
      request({ selectedPetIds: [PET_ID], persistHistory: true }),
      true,
    )).ok,
    false,
  );
});
