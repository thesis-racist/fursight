import assert from "node:assert/strict";
import { test } from "node:test";
import {
  type CheckRow,
  computePetHealth,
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
  assert.match(line, /Health state: Thriving/);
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
