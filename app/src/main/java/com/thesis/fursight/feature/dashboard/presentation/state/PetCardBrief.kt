package com.thesis.fursight.feature.dashboard.presentation.state

import com.thesis.fursight.core.model.LogEntry
import com.thesis.fursight.core.model.LogType
import com.thesis.fursight.core.util.PetWeightStatus
import java.time.LocalDate

/** How one of today's daily checks stands on the Home pet card. */
internal enum class DailyCheckMark { DONE, OFF, MISSING }

/** Today's appetite, stool and energy marks for one pet, in the order the card shows them. */
internal data class TodayChecks(
    val appetite: DailyCheckMark,
    val stool: DailyCheckMark,
    val energy: DailyCheckMark
) {
    val entries: List<Pair<LogType, DailyCheckMark>>
        get() = listOf(LogType.APPETITE to appetite, LogType.STOOL to stool, LogType.ENERGY to energy)
    val missing: List<LogType> get() = entries.filter { it.second == DailyCheckMark.MISSING }.map { it.first }
}

/** The codes that make a daily check "off" (the same signs the care priority treats as concerns). */
private val OFF_CODES = mapOf(
    LogType.APPETITE to setOf("VERY_POOR", "LOW"),
    LogType.STOOL to setOf("BLOOD_PRESENT", "DIARRHEA", "MUCUS_PRESENT", "LOOSE"),
    LogType.ENERGY to setOf("LETHARGIC", "FEAR", "ANXIETY", "ANGER")
)

/** Today's marks from the latest log of each check; a check with no log today is missing. */
internal fun todayChecks(petId: String, logs: List<LogEntry>, today: LocalDate): TodayChecks {
    val todays = logs.filter { it.petId == petId && it.date == today }
    fun mark(type: LogType): DailyCheckMark {
        val latest = todays.filter { it.type == type }
            .maxWithOrNull(compareBy<LogEntry> { it.createdAtMillis }.thenBy { it.id })
            ?: return DailyCheckMark.MISSING
        return if (latest.categoryCode in OFF_CODES.getValue(type)) DailyCheckMark.OFF else DailyCheckMark.DONE
    }
    return TodayChecks(mark(LogType.APPETITE), mark(LogType.STOOL), mark(LogType.ENERGY))
}

internal enum class PetCardIcon { APPETITE, STOOL, ENERGY, WEIGHT, CARE, CHECKS, DONE }

/**
 * The Home pet card's one short message (owner decision, 2026-11-13: the photo stays the hero,
 * so the card says one thing and the whole card opens the profile for the rest).
 */
internal data class PetCardBrief(val icon: PetCardIcon, val title: String)

private val dailyTypes = setOf(LogType.APPETITE, LogType.STOOL, LogType.ENERGY)

private fun subjectOf(type: LogType): String = when (type) {
    LogType.APPETITE -> "Appetite"
    LogType.STOOL -> "Stool"
    else -> "Energy"
}

internal fun petCardBrief(
    card: PetCareCardState,
    logs: List<LogEntry>,
    today: LocalDate,
    checks: TodayChecks = todayChecks(card.pet.id, logs, today)
): PetCardBrief {
    val source = card.sourceLogId?.let { id -> logs.firstOrNull { it.id == id } }

    // A daily-check concern names what is off; on its last day it asks for a follow-up.
    if (card.priority == CarePriority.ATTENTION && card.concernLevel != null &&
        source != null && source.type in dailyTypes
    ) {
        val subject = subjectOf(source.type)
        val icon = when (source.type) {
            LogType.APPETITE -> PetCardIcon.APPETITE
            LogType.STOOL -> PetCardIcon.STOOL
            else -> PetCardIcon.ENERGY
        }
        val title = concernFollowUpNudge(card, source, today)?.first ?: when {
            card.isUrgent && source.categoryCode == "BLOOD_PRESENT" -> "Blood in stool"
            card.isUrgent -> "$subject needs a closer look"
            else -> "$subject is a little off"
        }
        return PetCardBrief(icon, title)
    }

    // A weight outside the breed range is mention-only.
    val weightStatus = card.weightAssessment?.status
    if (card.priority == CarePriority.ATTENTION &&
        (weightStatus == PetWeightStatus.ABOVE_EXPECTED_RANGE || weightStatus == PetWeightStatus.BELOW_EXPECTED_RANGE)
    ) {
        return PetCardBrief(
            PetCardIcon.WEIGHT,
            if (weightStatus == PetWeightStatus.ABOVE_EXPECTED_RANGE) "Weight looks high" else "Weight looks low"
        )
    }

    if (card.priority == CarePriority.FOLLOW_UP) {
        val due = if (card.headline.contains("overdue")) "overdue" else "due today"
        return PetCardBrief(PetCardIcon.CARE, "${card.detail} $due")
    }

    val missing = checks.missing.size
    return when (missing) {
        0 -> PetCardBrief(PetCardIcon.DONE, "All checks done today")
        3 -> PetCardBrief(PetCardIcon.CHECKS, "Daily checks to do")
        1 -> PetCardBrief(PetCardIcon.CHECKS, "1 daily check left")
        else -> PetCardBrief(PetCardIcon.CHECKS, "$missing daily checks left")
    }
}
