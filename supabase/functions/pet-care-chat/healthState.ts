// Pet tone and state for the AI context: a port of the Android PetTone.kt so the
// assistant reads the same state the owner sees as a colour. Structured codes only;
// log notes never enter this calculation. Spec: .agents/pet-tone-and-state-spec.md.
//
// Weight is left out on both sides: it is mention-only and never moves the state (owner
// decision, 2026-11-13). The concern rules mirror PetCarePriority.kt: the latest log of each
// daily check counts only within the 3-day concern window, a serious sign that repeats on
// another day is urgent, and two severe signs at once are urgent.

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

/** The concern currently holding the state, as the app shows it on the pet card. */
export type CurrentConcern = {
  type: "APPETITE" | "STOOL" | "ENERGY";
  code: string;
  loggedOn: string;
  /** Seen on another day within 2 days of the latest log. */
  repeated: boolean;
  urgent: boolean;
};

export type PetHealth = {
  state: HealthStateName;
  direction: "RISING" | "STEADY" | "FALLING";
  driver: "APPETITE" | "STOOL" | "ENERGY" | null;
  silentDays: number;
  /** Today first; G green, L lime, A amber, O orange, R red, "-" no daily check. */
  days: string[];
  /** The strongest current concern; null when nothing recent is off. */
  concern?: CurrentConcern | null;
  followUps?: ConcernFollowUp[];
};

type ConcernFollowUp = {
  type: Daily;
  code: string;
  date: string;
  laterChecks: { date: string; code: string }[];
  returned: boolean;
};

export const STATE_LABELS: Record<HealthStateName, string> = {
  THRIVING: "Doing great",
  STEADY: "Doing well",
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

/** A concern counts for today and the 2 days before (CONCERN_WINDOW_DAYS in the app). */
const CONCERN_WINDOW_DAYS = 3;
/** A sign seen again within this many days of the latest log is a pattern. */
const RECURRENCE_DAYS = 2;
/** Mucus, diarrhea, very poor appetite, repeated tiredness and blood; two at once are urgent. */
const SEVERE_SCORE = 75;
/** The serious code of each check and the codes that count as seeing it again. */
const REPEAT_CODES: Record<Daily, [string, string[]]> = {
  STOOL: ["DIARRHEA", ["DIARRHEA", "BLOOD_PRESENT"]],
  APPETITE: ["VERY_POOR", ["VERY_POOR"]],
  ENERGY: ["LETHARGIC", ["LETHARGIC"]],
};

/** Concern strength, as the app's care priority scores it; null when not a concern. */
function concernScore(
  type: Daily,
  code: string,
  repeated: boolean,
): number | null {
  switch (`${type}:${code}`) {
    case "STOOL:BLOOD_PRESENT":
      return 100;
    case "STOOL:DIARRHEA":
      return repeated ? 95 : 90;
    case "STOOL:MUCUS_PRESENT":
      return 75;
    case "STOOL:LOOSE":
      return 65;
    case "APPETITE:VERY_POOR":
      return repeated ? 92 : 85;
    case "APPETITE:LOW":
      return 60;
    case "ENERGY:LETHARGIC":
      return repeated ? 80 : 55;
    case "ENERGY:FEAR":
    case "ENERGY:ANXIETY":
    case "ENERGY:ANGER":
      return 50;
    default:
      return null;
  }
}

/** Owner words for a stored daily-check code, the same words the app shows. */
const CHECK_WORDS: Record<string, string> = {
  "APPETITE:NORMAL": "normal appetite",
  "APPETITE:GOOD": "very good appetite",
  "APPETITE:VERY_GOOD": "excellent appetite",
  "APPETITE:LOW": "low appetite",
  "APPETITE:VERY_POOR": "very poor appetite",
  "STOOL:NORMAL": "normal stool",
  "STOOL:SOFT": "soft stool",
  "STOOL:HARD": "hard stool",
  "STOOL:LOOSE": "loose stool",
  "STOOL:MUCUS_PRESENT": "mucus in stool",
  "STOOL:DIARRHEA": "diarrhea",
  "STOOL:BLOOD_PRESENT": "blood in stool",
  "ENERGY:JOY": "happy",
  // LOVE is retired in the app and reads as Happy.
  "ENERGY:LOVE": "happy",
  "ENERGY:ENERGETIC": "energetic",
  "ENERGY:ANXIETY": "anxious",
  "ENERGY:FEAR": "sad",
  "ENERGY:ANGER": "angry",
  "ENERGY:LETHARGIC": "tired",
};

/** "low appetite", "blood in stool", "anxious"; null for codes without a word. */
export function checkWords(type: string, code: string | null): string | null {
  return code ? CHECK_WORDS[`${type}:${code}`] ?? null : null;
}

/** The concern in plain words with its day, e.g. "diarrhea on more than one day (latest today)". */
export function describeConcern(
  concern: CurrentConcern,
  today: string,
): string {
  const words = checkWords(concern.type, concern.code) ??
    concern.code.toLowerCase().replaceAll("_", " ");
  const what = concern.type === "ENERGY" ? `seemed ${words}` : words;
  const when = concern.loggedOn === today
    ? "today"
    : concern.loggedOn === shiftDate(today, -1)
    ? "yesterday"
    : `on ${concern.loggedOn}`;
  return concern.repeated
    ? `${what} on more than one day (latest ${when})`
    : `${what}, logged ${when}`;
}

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

/** The latest row of a check: newest log date, then newest created, as the app decides. */
function latestOf(rows: CheckRow[], type: Daily): CheckRow | undefined {
  return rows
    .filter((row) => row.type === type)
    .sort((a, b) =>
      b.loggedOn.localeCompare(a.loggedOn) ||
      b.createdAt.localeCompare(a.createdAt)
    )[0];
}

function concernFollowUps(rows: CheckRow[], today: string): ConcernFollowUp[] {
  return DAILY.flatMap((type) => {
    const checks = Array.from({ length: WINDOW_DAYS }, (_, index) => {
      const date = shiftDate(today, -index);
      const day = rows.filter((row) => row.loggedOn === date);
      // A normal entry on the same day must not hide a blood flag.
      const check = (type === "STOOL" && day.find((row) =>
        row.type === type && row.categoryCode === "BLOOD_PRESENT"
      )) || latestOf(day, type);
      return check?.categoryCode ? [{ date, code: check.categoryCode }] : [];
    }).flat();
    const isConcern = (code: string) =>
      concernScore(type, code, false) !== null;
    const index = checks.findIndex(({ code }) => isConcern(code));
    if (index < 0) return [];
    const previous = checks.slice(index + 1);
    const earlierNormal = previous.findIndex(({ code }) =>
      !isConcern(code) && POINTS[type](code) >= 4
    );
    return [{
      type,
      ...checks[index],
      laterChecks: checks.slice(0, index).slice(0, 3).reverse(),
      returned: earlierNormal >= 0 &&
        previous.slice(earlierNormal + 1).some(({ code }) => isConcern(code)),
    }];
  }).sort((a, b) => b.date.localeCompare(a.date));
}

export function formatConcernFollowUp(followUp: ConcernFollowUp): string {
  const { type, code, date, laterChecks, returned } = followUp;
  const sign = checkWords(type, code) ?? type.toLowerCase();
  const later = laterChecks.flatMap((check) => {
    const words = checkWords(type, check.code);
    return words ? [`${words} on ${check.date}`] : [];
  });
  return [
    `${sign} logged on ${date}${
      returned ? " after an earlier normal check" : ""
    }`,
    later.length
      ? `later checks: ${later.join(", ")}`
      : "no later check for this sign",
  ].join("; ") + ".";
}

/**
 * The strongest current concern, mirroring prioritizePetsForCare in the app: the latest log
 * of each check counts only within the concern window; a serious sign seen again within 2 days
 * of it is urgent, blood is urgent, and two severe signs at once make the top one urgent.
 */
export function currentConcern(
  petRows: CheckRow[],
  today: string,
): CurrentConcern | null {
  const windowStart = shiftDate(today, -(CONCERN_WINDOW_DAYS - 1));
  const found = DAILY.flatMap((type) => {
    const latest = latestOf(petRows, type);
    if (!latest?.categoryCode || latest.loggedOn < windowStart) return [];
    const [serious, repeatCodes] = REPEAT_CODES[type];
    const repeatStart = shiftDate(latest.loggedOn, -RECURRENCE_DAYS);
    const repeated = latest.categoryCode === serious &&
      petRows.some((row) =>
        row.type === type && repeatCodes.includes(row.categoryCode ?? "") &&
        row.loggedOn !== latest.loggedOn && row.loggedOn >= repeatStart &&
        row.loggedOn <= latest.loggedOn
      );
    const score = concernScore(type, latest.categoryCode, repeated);
    if (score === null) return [];
    const urgent = latest.categoryCode === "BLOOD_PRESENT" || repeated;
    return [{
      score,
      concern: {
        type,
        code: latest.categoryCode,
        loggedOn: latest.loggedOn,
        repeated,
        urgent,
      } as CurrentConcern,
    }];
  }).sort((a, b) => b.score - a.score);
  if (found.length === 0) return null;
  const top = found[0].concern;
  const severe = found.filter(({ score }) => score >= SEVERE_SCORE).length;
  return severe >= 2 ? { ...top, urgent: true } : top;
}

/**
 * [vaccinationDueDates] are the next-due dates of the pet's vaccination records; a date before
 * a given day makes that day's vaccines partial, as the app scores each day.
 */
export function computePetHealth(
  pet: { id: string; vaccinated: boolean },
  rows: CheckRow[],
  today: string,
  vaccinationDueDates: string[] = [],
  hasVaccineLog = false,
): PetHealth {
  const petRows = rows.filter((row) =>
    row.petId === pet.id && row.loggedOn <= today
  );
  const vaccinesOn = (date: string) =>
    pet.vaccinated && !vaccinationDueDates.some((due) => due < date)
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
      target = Math.round(
        Math.min(0.8 * checks + 0.2 * vaccinesOn(date) * 20, cap),
      );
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

  // Concern overrides, mirroring the app: an urgent concern (or blood in the last 2 days)
  // makes the state urgent, and any current concern holds it at Observe or worse.
  const bloodStart = shiftDate(today, -RECURRENCE_DAYS);
  const bloodRecently = petRows.some((row) =>
    row.type === "STOOL" && row.categoryCode === "BLOOD_PRESENT" &&
    row.loggedOn >= bloodStart
  );
  const concern = currentConcern(petRows, today);
  let finalState: HealthStateName = state ?? "QUIET";
  if (bloodRecently || concern?.urgent) finalState = "URGENT";
  else if (concern && !NEEDS_LOOK.has(finalState)) finalState = "OBSERVE";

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
    concern,
    followUps: concernFollowUps(petRows, today),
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
export function formatPetHealth(
  health: PetHealth,
  today: string = new Date().toISOString().slice(0, 10),
): string {
  const parts = [
    `Care summary: ${STATE_LABELS[health.state]}.`,
    health.direction === "FALLING"
      ? "Recent check-ins have become less reassuring."
      : health.direction === "RISING"
      ? "Recent check-ins have become more reassuring."
      : "The recent pattern has changed little.",
    health.concern
      ? `Recorded change: ${describeConcern(health.concern, today)}.`
      : "No current daily-check concern was flagged; this does not confirm health or recovery.",
    health.driver
      ? `The check to follow is ${
        health.driver === "APPETITE"
          ? "eating"
          : health.driver === "ENERGY"
          ? "energy and mood"
          : "stool"
      }.`
      : "",
    health.silentDays > 0
      ? `The last daily check was ${health.silentDays} days ago.`
      : "",
  ];
  return parts.filter(Boolean).join(" ");
}
