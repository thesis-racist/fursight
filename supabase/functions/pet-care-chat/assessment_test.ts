import assert from "node:assert/strict";
import {
  assessmentForHealth,
  assessmentMessages,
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
  const nextStep = "Log Daisy's next stool check.";
  const assessment = assessmentForHealth(
    JSON.stringify({ ...reply, nextStep }),
    health,
    today,
  );
  assert.match(
    assessment?.evidence ?? "",
    /blood in stool logged on 2026-11-16.*normal stool on 2026-11-19/,
  );
  assert.equal(assessment?.nextStep, nextStep);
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
  assert.match(messages[0].content, /follow-up is missing/);
  assert.match(messages[1].content, /Vetted reference notes/);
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
  const quiet = computePetHealth(dog, history, today);
  assert.equal(
    assessmentForHealth(JSON.stringify(reply), quiet, today)?.status,
    "NOT_ENOUGH_INFORMATION",
  );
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
