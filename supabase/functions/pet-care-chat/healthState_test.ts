import assert from "node:assert/strict";
import { test } from "node:test";
import {
  type CheckRow,
  checkWords,
  computePetHealth,
  describeConcern,
  formatPetHealth,
  trimDailyLogs,
} from "./healthState.ts";

// Same scenarios as the Android PetToneTest, so the two implementations stay aligned.
const today = "2026-11-11";
const pet = { id: "mochi", vaccinated: true };

function shift(days: number): string {
  const date = new Date(`${today}T00:00:00Z`);
  date.setUTCDate(date.getUTCDate() - days);
  return date.toISOString().slice(0, 10);
}

function day(
  daysAgo: number,
  appetite: string | null,
  stool: string | null,
  energy: string | null,
): CheckRow[] {
  const date = shift(daysAgo);
  return ([
    ["APPETITE", appetite],
    ["STOOL", stool],
    ["ENERGY", energy],
  ] as const)
    .filter(([, code]) => code !== null)
    .map(([type, code], i) => ({
      petId: pet.id,
      loggedOn: date,
      type,
      categoryCode: code,
      createdAt: `${date}T0${i}:00:00Z`,
    }));
}

const range = (from: number, to: number) =>
  Array.from({ length: to - from + 1 }, (_, i) => from + i);
const good = (d: number) => day(d, "GOOD", "NORMAL", "JOY");
const rough = (d: number) => day(d, "LOW", "LOOSE", "FEAR");

test("a healthy fortnight is thriving", () => {
  const health = computePetHealth(pet, range(0, 13).flatMap(good), today);
  assert.equal(health.state, "THRIVING");
  assert.equal(health.days[0], "G");
});

test("a mildly off day without a concern raises no flag", () => {
  const health = computePetHealth(pet, [
    ...range(1, 13).flatMap(good),
    ...day(0, "NORMAL", "SOFT", "JOY"),
  ], today);
  assert.equal(health.state, "THRIVING");
});

test("a logged concern such as low appetite holds at least observe, as in the app", () => {
  const health = computePetHealth(pet, [
    ...range(1, 13).flatMap(good),
    ...day(0, "LOW", "SOFT", "JOY"),
  ], today);
  assert.equal(health.state, "OBSERVE");
});

test("a sustained slide reaches observe and falls", () => {
  const health = computePetHealth(pet, [
    ...range(4, 13).flatMap(good),
    ...range(0, 3).flatMap(rough),
  ], today);
  assert.equal(health.state, "OBSERVE");
  assert.equal(health.direction, "FALLING");
});

test("blood earlier today is urgent even after a normal stool", () => {
  const rows = [
    ...range(1, 13).flatMap(good),
    ...day(0, "GOOD", "BLOOD_PRESENT", "JOY"),
    {
      petId: pet.id,
      loggedOn: today,
      type: "STOOL",
      categoryCode: "NORMAL",
      createdAt: `${today}T09:00:00Z`,
    },
  ];
  assert.equal(computePetHealth(pet, rows, today).state, "URGENT");
});

test("silence turns quiet", () => {
  const health = computePetHealth(pet, range(5, 13).flatMap(good), today);
  assert.equal(health.state, "QUIET");
  assert.equal(health.silentDays, 5);
  assert.equal(health.days[0], "-");
});

test("diarrhea on two days is urgent", () => {
  const rows = [
    ...range(2, 13).flatMap(good),
    ...day(1, "GOOD", "DIARRHEA", "JOY"),
    ...day(0, "GOOD", "DIARRHEA", "JOY"),
  ];
  assert.equal(computePetHealth(pet, rows, today).state, "URGENT");
});

test("the driver is the check low on most recent days", () => {
  const rows = [
    ...range(3, 13).flatMap(good),
    ...range(0, 2).flatMap((d) => day(d, "LOW", "NORMAL", "JOY")),
  ];
  assert.equal(computePetHealth(pet, rows, today).driver, "APPETITE");
});

test("the context line carries no numeric scores", () => {
  const line = formatPetHealth(
    computePetHealth(pet, range(0, 13).flatMap(good), today),
  );
  assert.match(line, /Care summary: Doing great/);
  assert.doesNotMatch(line, /\b\d{2,3}\b(?! days)/);
});

test("old raw daily checks are trimmed only for pets with a state", () => {
  const logs = [
    { petId: "mochi", loggedOn: shift(0), type: "STOOL" },
    { petId: "mochi", loggedOn: shift(2), type: "APPETITE" },
    { petId: "mochi", loggedOn: shift(5), type: "APPETITE" },
    { petId: "mochi", loggedOn: shift(9), type: "WEIGHT" },
    { petId: "luna", loggedOn: shift(9), type: "STOOL" },
  ];
  const health = {
    mochi: computePetHealth(pet, range(0, 13).flatMap(good), today),
  };

  const kept = trimDailyLogs(logs, health, today, 3);

  assert.deepEqual(
    kept.map((log) => `${log.petId}-${log.type}-${log.loggedOn}`),
    [
      `mochi-STOOL-${shift(0)}`,
      `mochi-APPETITE-${shift(2)}`,
      `mochi-WEIGHT-${shift(9)}`,
      `luna-STOOL-${shift(9)}`,
    ],
  );
});

test("a concern expires after 3 days without a newer log of that check", () => {
  const rows = [
    ...range(5, 13).flatMap(good),
    ...day(4, "LOW", "NORMAL", "JOY"),
    ...range(0, 3).flatMap((d) => day(d, null, "NORMAL", "JOY")),
  ];
  const health = computePetHealth(pet, rows, today);
  assert.equal(health.concern, null);
  assert.notEqual(health.state, "OBSERVE");
});

test("a concern within 3 days is reported in owner words", () => {
  const rows = [
    ...range(3, 13).flatMap(good),
    ...day(2, "LOW", "NORMAL", "JOY"),
    ...range(0, 1).flatMap((d) => day(d, null, "NORMAL", "JOY")),
  ];
  const health = computePetHealth(pet, rows, today);
  assert.equal(health.state, "OBSERVE");
  assert.equal(health.concern?.code, "LOW");
  assert.match(
    formatPetHealth(health, today),
    /Recorded change: low appetite, logged on 2026-11-09/,
  );
});

test("diarrhea that settled today is not urgent, as in the app", () => {
  const rows = [
    ...range(3, 13).flatMap(good),
    ...day(2, "GOOD", "DIARRHEA", "JOY"),
    ...day(1, "GOOD", "DIARRHEA", "JOY"),
    ...day(0, "GOOD", "NORMAL", "JOY"),
  ];
  const health = computePetHealth(pet, rows, today);
  assert.notEqual(health.state, "URGENT");
  assert.equal(health.concern, null);
});

test("two severe signs at once are urgent", () => {
  const rows = [
    ...range(1, 13).flatMap(good),
    ...day(0, "VERY_POOR", "DIARRHEA", "JOY"),
  ];
  const health = computePetHealth(pet, rows, today);
  assert.equal(health.state, "URGENT");
  assert.equal(health.concern?.code, "DIARRHEA");
  assert.equal(health.concern?.urgent, true);
});

test("repeated diarrhea is described as more than one day", () => {
  const rows = [
    ...range(2, 13).flatMap(good),
    ...day(1, "GOOD", "DIARRHEA", "JOY"),
    ...day(0, "GOOD", "DIARRHEA", "JOY"),
  ];
  const concern = computePetHealth(pet, rows, today).concern!;
  assert.equal(
    describeConcern(concern, today),
    "diarrhea on more than one day (latest today)",
  );
});

test("owner words replace raw codes and Love reads as happy", () => {
  assert.equal(checkWords("ENERGY", "ANXIETY"), "anxious");
  assert.equal(checkWords("ENERGY", "LOVE"), "happy");
  assert.equal(checkWords("STOOL", "BLOOD_PRESENT"), "blood in stool");
  assert.equal(checkWords("APPETITE", "VERY_POOR"), "very poor appetite");
  assert.equal(checkWords("APPETITE", "VERY_GOOD"), "excellent appetite");
  assert.equal(checkWords("APPETITE", "GOOD"), "very good appetite");
  assert.equal(checkWords("WEIGHT", null), null);
});

test("an overdue vaccination lowers only the days after its due date", () => {
  const steady = (d: number) => day(d, "NORMAL", "SOFT", null);
  const rows = range(0, 13).flatMap(steady);
  assert.equal(
    computePetHealth(pet, rows, today).days.join(""),
    "G".repeat(14),
  );
  assert.equal(
    computePetHealth(pet, rows, today, [shift(3)]).days.join(""),
    "LLL" + "G".repeat(11),
  );
});
