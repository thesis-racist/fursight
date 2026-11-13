import assert from "node:assert/strict";
import { test } from "node:test";
import { resolveLocalDate } from "./request.ts";

const now = new Date("2026-11-12T23:30:00Z"); // 07:30 on 2026-11-13 in the Philippines

test("the phone's local date is used when it is within a day of UTC", () => {
  assert.equal(resolveLocalDate("2026-11-13", now), "2026-11-13");
  assert.equal(resolveLocalDate("2026-11-11", now), "2026-11-11");
});

test("a missing, malformed or far-off date falls back to UTC", () => {
  assert.equal(resolveLocalDate(undefined, now), "2026-11-12");
  assert.equal(resolveLocalDate("13/11/2026", now), "2026-11-12");
  assert.equal(resolveLocalDate("2026-02-30", now), "2026-11-12");
  assert.equal(resolveLocalDate("2026-11-20", now), "2026-11-12");
});
