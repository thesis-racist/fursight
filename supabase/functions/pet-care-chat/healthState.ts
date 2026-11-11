// Pet tone and state for the AI context: a port of the Android PetTone.kt so the
// assistant reads the same state the owner sees as a colour. Structured codes only;
// log notes never enter this calculation. Spec: .agents/pet-tone-and-state-spec.md.
//
// Not ported: weight scoring (breed ranges are not loaded server-side, so weight is
// treated as unmeasured, matching the Android "no reference" rule) and the
// two-severe-signs-at-once escalation.

export type CheckRow = {
  petId: string;
  loggedOn: string; // YYYY-MM-DD
  type: string;
  categoryCode: string | null;
  createdAt: string;
};

export type HealthStateName =
  | "THRIVING"
  | "STEADY"
  | "DRIFTING"
  | "OBSERVE"
  | "CONCERN"
  | "URGENT"
  | "RECOVERING"
  | "QUIET";

export type PetHealth = {
  state: HealthStateName;
  direction: "RISING" | "STEADY" | "FALLING";
  driver: "APPETITE" | "STOOL" | "ENERGY" | null;
  silentDays: number;
  /** Today first; G green, L lime, A amber, O orange, R red, "-" no daily check. */
  days: string[];
};

export const STATE_LABELS: Record<HealthStateName, string> = {
  THRIVING: "Thriving",
  STEADY: "Steady",
  DRIFTING: "Drifting",
  OBSERVE: "Observe",
  CONCERN: "Needs a closer look",
  URGENT: "Contact your vet",
  RECOVERING: "Recovering",
  QUIET: "Quiet",
};

const WINDOW_DAYS = 14;
const ALPHA_DOWN = 0.4;
const ALPHA_UP = 0.25;
const BLOOD_TONE = 15;
const AMBER_CAP = 59;
const HYSTERESIS = 4;
const SLOPE_DAYS = 3;
const SLOPE_TRIGGER = 6;
const QUIET_AFTER_DAYS = 4;
const OBSERVE_TO_CONCERN_DAYS = 3;
const DAILY = ["APPETITE", "STOOL", "ENERGY"] as const;
type Daily = typeof DAILY[number];

const CONCERN_CODES: Record<Daily, string[]> = {
  STOOL: ["BLOOD_PRESENT", "DIARRHEA", "MUCUS_PRESENT", "LOOSE"],
  APPETITE: ["VERY_POOR", "LOW"],
  ENERGY: ["FEAR", "ANXIETY", "ANGER", "LETHARGIC"],
};
const SERIOUS_REPEAT: Record<Daily, string> = {
  STOOL: "DIARRHEA",
  APPETITE: "VERY_POOR",
  ENERGY: "LETHARGIC",
};

export function appetitePoints(code: string | null): number {
  switch (code) {
    case "VERY_POOR":
      return 1;
    case "LOW":
      return 2;
    case "NORMAL":
      return 4;
    case "GOOD":
    case "VERY_GOOD":
      return 5;
    default:
      return 0;
  }
}

export function stoolPoints(code: string | null): number {
  switch (code) {
    case "NORMAL":
      return 5;
    case "SOFT":
      return 4;
    case "HARD":
    case "LOOSE":
      return 3;
    case "MUCUS_PRESENT":
    case "DIARRHEA":
      return 2;
    case "BLOOD_PRESENT":
      return 1;
    default:
      return 0;
  }
}

export function energyPoints(code: string | null): number {
  switch (code) {
    case "ENERGETIC":
    case "JOY":
    case "LOVE":
      return 5;
    case "ANXIETY":
      return 3;
    case "FEAR":
    case "ANGER":
      return 2;
    case "LETHARGIC":
      return 1;
    default:
      return 0;
  }
}

const POINTS: Record<Daily, (code: string | null) => number> = {
  APPETITE: appetitePoints,
  STOOL: stoolPoints,
  ENERGY: energyPoints,
};

function shiftDate(isoDate: string, days: number): string {
  const date = new Date(`${isoDate}T00:00:00Z`);
  date.setUTCDate(date.getUTCDate() + days);
  return date.toISOString().slice(0, 10);
}

function grade(target: number): string {
  if (target >= 80) return "G";
  if (target >= 62) return "L";
  if (target >= 45) return "A";
  if (target >= 25) return "O";
  return "R";
}

const LEVELS: [HealthStateName, number][] = [
  ["THRIVING", 85],
  ["STEADY", 65],
  ["OBSERVE", 45],
  ["CONCERN", 30],
  ["URGENT", 0],
];

function levelFor(
  tone: number,
  previous: HealthStateName | null,
): HealthStateName {
  const raw = LEVELS.find(([, floor]) => tone >= floor)![0];
  const prevLevel: HealthStateName | null = previous === "DRIFTING"
    ? "STEADY"
    : previous === "RECOVERING"
    ? "OBSERVE"
    : previous === "QUIET"
    ? null
    : previous;
  if (prevLevel === null) return raw;
  const rawIndex = LEVELS.findIndex(([name]) => name === raw);
  const prevIndex = LEVELS.findIndex(([name]) => name === prevLevel);
  if (rawIndex < prevIndex) {
    const boundary = LEVELS[prevIndex - 1][1];
    if (tone < boundary + HYSTERESIS) return prevLevel;
  }
  return raw;
}

const NEEDS_LOOK = new Set<HealthStateName>(["OBSERVE", "CONCERN", "URGENT"]);

/** Latest row first for the same date and type, as the Android "latest log wins" rule. */
function latestOf(rows: CheckRow[], type: Daily): CheckRow | undefined {
  return rows
    .filter((row) => row.type === type)
    .sort((a, b) => b.createdAt.localeCompare(a.createdAt))[0];
}

export function computePetHealth(
  pet: { id: string; vaccinated: boolean },
  rows: CheckRow[],
  today: string,
  hasOverdueVaccination = false,
  hasVaccineLog = false,
): PetHealth {
  const petRows = rows.filter((row) =>
    row.petId === pet.id && row.loggedOn <= today
  );
  const vaccines = pet.vaccinated && !hasOverdueVaccination
    ? 5
    : pet.vaccinated || hasVaccineLog
    ? 3
    : 1;

  let tone: number | null = null;
  let amberLock: Daily | null = null;
  let silent = 0;
  let state: HealthStateName | null = null;
  let observeRun = 0;
  let worstRecent = 0;
  const tones: (number | null)[] = [];
  const grades: string[] = [];
  const dayPoints: Record<Daily, number>[] = [];

  for (let offset = WINDOW_DAYS - 1; offset >= 0; offset--) {
    const date = shiftDate(today, -offset);
    const dayRows = petRows.filter((row) => row.loggedOn === date);
    const latest = Object.fromEntries(
      DAILY.map((type) => [type, latestOf(dayRows, type)]),
    ) as Record<
      Daily,
      CheckRow | undefined
    >;
    const points = Object.fromEntries(
      DAILY.map((
        type,
      ) => [type, POINTS[type](latest[type]?.categoryCode ?? null)]),
    ) as Record<Daily, number>;
    dayPoints.push(points);

    const blood = dayRows.some((row) =>
      row.type === "STOOL" && row.categoryCode === "BLOOD_PRESENT"
    );
    const redFlag = blood
      ? "BLOOD"
      : latest.STOOL?.categoryCode === "DIARRHEA"
      ? "DIARRHEA"
      : latest.APPETITE?.categoryCode === "VERY_POOR"
      ? "VERY_POOR"
      : null;
    const cap = redFlag === "BLOOD" ? 39 : redFlag ? 59 : 100;

    const logged = DAILY.map((type) => points[type]).filter((value) =>
      value > 0
    );
    let target: number | null = null;
    if (logged.length > 0) {
      const checks = (logged.reduce((sum, value) =>
        sum + value, 0) / logged.length) * 20;
      target = Math.round(Math.min(0.8 * checks + 0.2 * vaccines * 20, cap));
    }
    grades.push(target === null ? "-" : grade(target));

    if (target === null) {
      if (tone !== null) silent++;
    } else {
      silent = 0;
      if (tone === null) {
        tone = target;
      } else {
        const alpha: number = target < tone ? ALPHA_DOWN : ALPHA_UP;
        tone = tone + alpha * (target - tone);
      }
      if (redFlag === "DIARRHEA") amberLock = "STOOL";
      else if (redFlag === "VERY_POOR") amberLock = "APPETITE";
      else if (amberLock && points[amberLock] >= 4) amberLock = null;
      if (amberLock) tone = Math.min(tone, AMBER_CAP);
      if (redFlag === "BLOOD") tone = Math.min(tone, BLOOD_TONE);
    }
    tones.push(tone);

    let next: HealthStateName;
    if (tone === null) {
      next = "QUIET";
    } else {
      const current = Math.round(tone);
      const back = tones[tones.length - 1 - SLOPE_DAYS];
      const slope = back === null || back === undefined
        ? 0
        : current - Math.round(back);
      const t1 = tones[tones.length - 2];
      const t2 = tones[tones.length - 3];
      const falling = t1 != null && t2 != null && tone < t1 - 0.5 &&
        t1 < t2 - 0.5;
      const rising = t1 != null && t2 != null && tone > t1 + 0.5 &&
        t1 > t2 + 0.5;
      let level = levelFor(current, state);
      observeRun = level === "OBSERVE" ? observeRun + 1 : 0;
      if (
        level === "OBSERVE" && observeRun >= OBSERVE_TO_CONCERN_DAYS &&
        slope <= 0
      ) level = "CONCERN";
      worstRecent = NEEDS_LOOK.has(level) ? 7 : Math.max(0, worstRecent - 1);
      if (silent >= QUIET_AFTER_DAYS) next = "QUIET";
      else if (
        (level === "THRIVING" || level === "STEADY") && falling &&
        slope <= -SLOPE_TRIGGER
      ) {
        next = "DRIFTING";
      } else if (
        level !== "URGENT" && level !== "CONCERN" && current < 80 && rising &&
        slope >= SLOPE_TRIGGER &&
        worstRecent > 0 && state !== null &&
        (NEEDS_LOOK.has(state) || state === "RECOVERING")
      ) {
        next = "RECOVERING";
      } else next = level;
    }
    state = next;
  }

  // Concern overrides, mirroring the Android care-priority urgency rules.
  const recentStart = shiftDate(today, -2);
  const recent = petRows.filter((row) => row.loggedOn >= recentStart);
  const bloodRecently = recent.some((row) =>
    row.type === "STOOL" && row.categoryCode === "BLOOD_PRESENT"
  );
  const repeated = DAILY.some((type) => {
    const days = new Set(
      recent.filter((row) =>
        row.type === type && row.categoryCode === SERIOUS_REPEAT[type]
      ).map((row) => row.loggedOn),
    );
    return days.size >= 2;
  });
  const latestConcern = DAILY.some((type) => {
    const latest = latestOf(petRows, type);
    return latest !== undefined &&
      CONCERN_CODES[type].includes(latest.categoryCode ?? "");
  });
  let finalState: HealthStateName = state ?? "QUIET";
  if (bloodRecently || repeated) finalState = "URGENT";
  else if (latestConcern && !NEEDS_LOOK.has(finalState)) finalState = "OBSERVE";

  const newest = tones[tones.length - 1];
  const back = tones[tones.length - 1 - SLOPE_DAYS];
  const slope = newest == null || back == null ? 0 : Math.round(newest - back);
  const recentPoints = dayPoints.slice(-5);
  const driverCounts = DAILY.map((type) =>
    [
      type,
      recentPoints.filter((points) => points[type] >= 1 && points[type] <= 2)
        .length,
    ] as const
  ).filter(([, count]) => count >= 3).sort((a, b) => b[1] - a[1]);

  return {
    state: finalState,
    direction: slope >= SLOPE_TRIGGER
      ? "RISING"
      : slope <= -SLOPE_TRIGGER
      ? "FALLING"
      : "STEADY",
    driver: driverCounts[0]?.[0] ?? null,
    silentDays: newest == null ? WINDOW_DAYS : silent,
    days: grades.reverse(),
  };
}

/**
 * Drops raw daily-check logs (appetite, stool, energy) older than [days] for pets that
 * have a computed health state, since the state already summarises the fortnight. Other
 * log types (weight, vaccines, notes) and pets without a state keep their logs.
 */
export function trimDailyLogs<
  T extends { petId: string; loggedOn: string; type: string },
>(
  logs: T[],
  health: Record<string, PetHealth>,
  today: string,
  days: number,
): T[] {
  const cutoff = shiftDate(today, -(days - 1));
  return logs.filter((log) =>
    !health[log.petId] ||
    !(DAILY as readonly string[]).includes(log.type) ||
    log.loggedOn >= cutoff
  );
}

/** One compact line per pet for the system context. No scores or numbers. */
export function formatPetHealth(health: PetHealth): string {
  const parts = [
    `Health state: ${STATE_LABELS[health.state]}`,
    `Direction: ${health.direction.toLowerCase()}`,
    `Main driver: ${health.driver ? health.driver.toLowerCase() : "none"}`,
    `Days without a daily check: ${health.silentDays}`,
    `Last 14 days, newest first (G green, L lime, A amber, O orange, R red, - not logged): ${
      health.days.join("")
    }`,
  ];
  return parts.join(" | ");
}
