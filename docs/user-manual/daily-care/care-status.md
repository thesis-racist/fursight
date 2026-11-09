---
description: How FurSight decides whether a pet is On track, needs care today, needs a follow-up, or needs a review.
---

# Care Status and Care Quests

FurSight gives each pet a **care status** based on its latest logs, its weight, and its scheduled care dates. The status sets the colour of the pet's card, the order of the Home carousel, and the items in **Care quests**.

## The four statuses

Statuses are checked in this order — the first one that applies wins.

| Status         | Shown when…                                                                                                   | Example headline                         | Suggested action      |
| -------------- | ------------------------------------------------------------------------------------------------------------- | ---------------------------------------- | --------------------- |
| **Care review**| The latest log of a type shows a concern, **or** the weight looks high/low for the breed                      | *Check in on Milo* / *Review Milo's weight* | **Review & update** / **Update weight** |
| **Follow-up**  | A scheduled care date is due today or overdue                                                                 | *Review Milo's overdue care*             | **Update** the care date |
| **Care today** | Nothing has been logged for the pet yet today                                                                 | *Time for Milo's care today*             | **Log care**          |
| **On track**   | The pet has at least one log today and no concerns or due care                                                | *Milo's care at a glance*                | —                     |

## What counts as a concern

| Log type   | Values that trigger a review (most serious first)                     |
| ---------- | ---------------------------------------------------------------------- |
| Stool      | Blood present, Diarrhea, Mucus present, Loose                          |
| Appetite   | Very poor, Low                                                         |
| Energy     | Anger, Anxiety, Sad                                                    |
| Weight     | Below or above the expected range for the breed                        |

Only the **latest** log of each type counts. Logging a newer, normal update clears the concern.

## Care quests

The **Care quests** card on Home turns these statuses — plus your scheduled care dates — into a to-do list. See [Home Dashboard → Care quests](home-dashboard.md#2-care-quests).

{% hint style="warning" %}
Care status is a helpful reminder, not a medical assessment. A pet showing **On track** can still be unwell. If you are worried, contact your veterinarian.
{% endhint %}
