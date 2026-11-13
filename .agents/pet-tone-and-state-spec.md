# Pet Tone and State: Draft Spec

Status: Implemented 2026-11-11 in `feature/dashboard/presentation/state/PetTone.kt` and
`supabase/functions/pet-care-chat/healthState.ts`. Numbers are starting values to be tuned with the adviser.
Implementation notes: Drifting and Recovering also require two moves in a row (one bad day is only a nudge);
hysteresis is applied on the tone (4 points) rather than as a 2-day delay, so the colour stays live.

## 1. Purpose

Each day is graded; the grades accumulate into a continuous colour (the **tone**) that shifts slowly and
visibly (green -> lime -> amber -> orange -> red and back). A named **state** is derived from the tone and
its direction. The colour is the user-facing signal (no number or meter is shown). The state is what
FurSight AI receives so it can feel aware of how the pet has been doing, not just what was logged.

This is pet health only. The owner's Care Score stays separate and never moves the tone.

## 2. Inputs and guarantees

- Inputs are structured `category_code` / `numeric_value` health logs plus the pet profile. Never note text.
- The tone is a deterministic replay of the last 14 days, oldest to newest. It stores nothing, so every
  device and the Edge Function compute the same value from the same logs.
- Logs older than 14 days never count (same as the Wellness Score).

## 3. Daily target (0-100)

Health, not effort, so a half-logged day is not a sad day (same principle as `petMood`).

```
checks  = average of the logged daily checks (appetite, stool, energy) points, scaled to 0-100
carry   = vaccine points, scaled to 0-100
target  = 0.8 * checks + 0.2 * carry          (reuses appetitePoints/stoolPoints/energyPoints/vaccinePoints)
```

Weight is not part of the target (owner decision, 2026-11-13): an off weight is mention-only
(card headline, Reminders, AI) and never moves the tone or state. A daily-check concern counts
only within 3 calendar days (`CONCERN_WINDOW_DAYS`). The UI shows the state, not the tone: one
colour and one fixed ring fill per state.

- A day with no daily check has **no target** (it holds the tone; see section 4).
- Red-flag caps apply to the target exactly as today: blood 39, diarrhea 59, very poor appetite 59.

## 4. Tone

```
tone_0   = first logged day's target            (no invented starting value)
tone_d   = tone_{d-1} + alpha * (target_d - tone_{d-1})
alpha    = 0.40 when target < tone (falls faster)
         = 0.25 when target > tone (recovers slower)
no data  -> tone_d = tone_{d-1}                  (hold)
```

Overrides, applied after smoothing:

- Blood in stool: `tone = min(tone, 15)` immediately.
- Diarrhea or very poor appetite: `tone = min(tone, 59)` and it cannot rise above 59 until a normal log of that
  same factor, matching the existing "until a normal stool is logged" rule.

Today updates live: every new log recomputes today's target and the pet card animates to the new tone.

## 5. Colour

Piecewise-linear interpolation between stops (interpolate in a perceptual space such as OKLab, not RGB):

| Tone | Colour |
|---|---|
| 100 | green |
| 80 | lime |
| 62 | yellow-amber |
| 45 | amber |
| 25 | orange |
| 0-10 | red |

- **Saturation is confidence.** 0-1 silent days: full. Fades linearly to about 35% by 5 silent days, drifting toward
  neutral grey. Grey means "unknown", never "fine".
- Never rely on colour alone: the state label and an icon or shape accompany the colour from Observe upward, and
  every state has a content description for screen readers.
- Tween 600 ms on change. Respect reduced-motion settings (snap instead of animating).
- The pet profile shows a 14-day strip where each day carries its own graded colour; the live colour is the smoothed
  result. This makes any drift explainable by looking at it.

## 6. States (level plus direction)

Let `T` = current tone, `s` = tone now minus tone 3 days ago, `q` = consecutive silent days.

| State | Label | Rule (enter) |
|---|---|---|
| Thriving | Doing great (was Thriving until 2026-11-13) | `T >= 85` and `s > -3` |
| Steady | Doing well (was Steady until 2026-11-13) | `65 <= T < 85`, not Drifting |
| Drifting | Drifting | `T >= 65` and `s <= -6` |
| Observe | Observe | `45 <= T < 65` |
| Concern | Needs a closer look | `30 <= T < 45`, or Observe held 3 or more days |
| Urgent | Contact your vet | `T < 30`, blood in stool in the last 2 days, two severe signs at once, or the same serious sign twice within 2 days |
| Recovering | Recovering | `T < 80`, `s >= +6`, and the state was Observe or worse within the last 7 days |
| Quiet | Quiet | `q >= 4` (overrides everything except Urgent from a flag in the last 2 days) |

Card text for Observe: "A little off today". Urgent must agree with the existing `ConcernLevel.URGENT` rules.

**Hysteresis.** Leaving a state requires crossing its boundary by 4 points, and a non-urgent change needs 2
consecutive days. Escalation to Urgent is immediate. Because the tone is replayed, state is carried day to day
inside the replay (no stored state).

**Driver.** For each factor, count days in the last 5 where its points were 2 or below. A factor with 3 or more is
the driver ("appetite"). The driver is shown to the AI, not as a number to the user.

## 7. What FurSight AI receives

Compact, derived, no notes, no scores shown to the user. Per pet:

```json
{
  "state": "DRIFTING",
  "direction": "FALLING",
  "colours14": ["G","G","L","L","A","-","-","L","L","G","G","G","G","G"],
  "driver": "APPETITE",
  "silentDays": 0,
  "lastConcernFollowedUp": true,
  "daysInState": 2
}
```

(`colours14` is newest first: G green, L lime, A amber, O orange, R red, `-` no data.)

Behaviour by state:

| State | AI behaviour |
|---|---|
| Thriving / Steady | Relaxed and short. Do not invent concerns. |
| Drifting | Mention the pattern and its driver lightly ("appetite has dipped three days"). No alarm. |
| Observe | Attentive. Suggest what to log or check. Say it is worth keeping an eye on. |
| Needs a closer look | Direct. Recommend a vet visit if it continues. |
| Contact your vet | Clear and calm. Advise contacting a vet. Never diagnose. |
| Recovering | Acknowledge improvement. Ease the tone. |
| Quiet | Admit limited data. Gently ask for a check-in. |

Guardrails: the AI never diagnoses and never states a score or number. It uses the state only as framing.
Medical records and attachment data remain excluded from AI context (see AGENTS.md).

## 8. Where it is computed

- Android: `PetTone.kt` in `feature/dashboard/presentation/state`, pure Kotlin, beside `WellnessScore.kt`.
- Server: a Deno port inside `pet-care-chat` so the client cannot forge the state and consent handling is unchanged.
- One shared set of golden fixtures (a log history in, expected tone and state out) is run by both the JVM tests and
  the Deno tests, so the two implementations cannot drift apart.

## 9. Naming changes this implies

Replace "Watch" / "Worth watching" with "Observe" in `WellnessBand`, `ConcernLevel`, UI strings and the tests that
assert them. Add `Drifting`, `Recovering` and `Quiet`.

## 10. Test plan (minimum)

- One amber day after a green run shifts the tone slightly and creates no flag.
- A slide of 3 or more consecutive worse days reaches Drifting, then Observe.
- A red day then recovery returns through orange and amber, not green in one step.
- Blood in stool snaps to red immediately, then recovers slowly.
- Silent days hold the tone, fade saturation, and reach Quiet at 4.
- A half-logged day does not lower the tone.
- Hysteresis: a tone oscillating around a boundary does not flip state each day.
- Golden fixtures pass in both Kotlin and Deno.

## 11. Open questions

1. Is the fall-fast, recover-slow asymmetry right, or does it feel sticky after a good day?
2. Are 8 states too many for the UI? Possibly show the label only from Observe upward.
3. Tuning of alpha, thresholds, and the 0.8 / 0.2 target split against real or simulated logs.
4. Should the Care Score ever influence AI tone, or stay purely as a separate signal?
