package com.thesis.fursight.feature.dashboard.presentation.state

import com.thesis.fursight.core.model.LogEntry
import com.thesis.fursight.core.model.LogType
import com.thesis.fursight.feature.dashboard.domain.model.UpcomingCare
import java.time.LocalDate
import java.time.LocalTime
import java.time.temporal.ChronoUnit

internal enum class CareQuestStage {
    REVIEW,
    TODAY,
    UPCOMING,
    CHECK_IN
}

internal enum class CareQuestKind {
    /** A logged concern that needs a follow-up look. */
    CONCERN,

    /** A scheduled care date from the calendar. */
    CARE_DATE,

    /** Today's appetite, stool or energy checks that are still missing. */
    DAILY_CHECKS
}

internal data class CareQuest(
    val id: String,
    val petId: String,
    val petName: String,
    val title: String,
    val detail: String,
    val stage: CareQuestStage,
    val kind: CareQuestKind,
    val priority: Int,
    val dueOn: LocalDate? = null,
    val dueTime: LocalTime? = null,
    val sourceLogId: String? = null,
    val missingChecks: List<LogType> = emptyList(),
    /** Only an urgent concern is shown in red; everything else stays on the amber or calm scale. */
    val isUrgent: Boolean = false,
    /** The household's lowest-Care pet; its check-in row stays separate when rows are grouped. */
    val isWeakestPet: Boolean = false,
    /** A concern on its last day that asks for a follow-up log; it opens the profile to log. */
    val isFollowUpNudge: Boolean = false
) {
    val isScheduled: Boolean get() = kind == CareQuestKind.CARE_DATE
}

/** Dates further out than this live only in the Calendar, not in today's reminders. */
private const val REMINDER_HORIZON_DAYS = 7L
private const val WEAKEST_PET_THRESHOLD = 70
private val dailyCheckOrder = listOf(LogType.APPETITE, LogType.STOOL, LogType.ENERGY)

/**
 * Today's ranked reminders. A logged concern comes first, then overdue care dates, the weakest
 * pet's missing checks, care due today, dates within a week, and finally other missing checks.
 */
internal fun buildCareQuests(
    cards: List<PetCareCardState>,
    upcomingCare: List<UpcomingCare>,
    today: LocalDate,
    logs: List<LogEntry> = emptyList(),
    careScoreByPetId: Map<String, Int> = emptyMap()
): List<CareQuest> {
    val namesById = cards.associate { it.pet.id to it.pet.name }
    val logsById = logs.associateBy { it.id }
    val concerns = cards.filter { it.priority == CarePriority.ATTENTION }.map { card ->
        val nudge = concernFollowUpNudge(card, card.sourceLogId?.let(logsById::get), today)
        CareQuest(
            id = "concern_${card.pet.id}",
            petId = card.pet.id,
            petName = card.pet.name,
            title = nudge?.first ?: card.headline,
            detail = nudge?.second ?: card.detail,
            stage = CareQuestStage.REVIEW,
            kind = CareQuestKind.CONCERN,
            priority = 90 + (card.sortScore / 20).coerceAtMost(9),
            sourceLogId = card.sourceLogId,
            isUrgent = card.isUrgent,
            isFollowUpNudge = nudge != null
        )
    }
    val careDates = upcomingCare.mapNotNull { care ->
        val petName = namesById[care.petId] ?: return@mapNotNull null
        val days = ChronoUnit.DAYS.between(today, care.dueOn)
        if (days > REMINDER_HORIZON_DAYS) return@mapNotNull null
        val (stage, priority) = when {
            days < 0 -> CareQuestStage.REVIEW to 80 + minOf(-days, 9L).toInt()
            days == 0L -> CareQuestStage.TODAY to 70
            else -> CareQuestStage.UPCOMING to 50 - days.toInt()
        }
        CareQuest(
            id = "care_${care.id}",
            petId = care.petId,
            petName = petName,
            title = care.title,
            detail = when (stage) {
                CareQuestStage.REVIEW -> "Overdue ${-days} day${if (days == -1L) "" else "s"}"
                CareQuestStage.TODAY -> "Due today"
                else -> "Coming up"
            },
            stage = stage,
            kind = CareQuestKind.CARE_DATE,
            priority = priority,
            dueOn = care.dueOn,
            dueTime = care.dueTime
        )
    }
    val weakestPetId = careScoreByPetId.takeIf { it.size >= 2 }
        ?.minByOrNull { it.value }
        ?.takeIf { it.value < WEAKEST_PET_THRESHOLD }
        ?.key
    val dailyChecks = cards.mapNotNull { card ->
        val logged = logs.asSequence()
            .filter { it.petId == card.pet.id && it.date == today }
            .map { it.type }
            .toSet()
        val missing = dailyCheckOrder.filterNot { it in logged }
        if (missing.isEmpty()) return@mapNotNull null
        val care = careScoreByPetId[card.pet.id]
        val isWeakest = card.pet.id == weakestPetId
        CareQuest(
            id = "checks_${card.pet.id}",
            petId = card.pet.id,
            petName = card.pet.name,
            title = "Log ${card.pet.name}'s ${missingChecksLabel(missing)}",
            detail = when {
                isWeakest && care != null -> "Your weakest pet · Care $care"
                else -> "${DAILY_CHECK_COUNT - missing.size} of $DAILY_CHECK_COUNT daily checks done"
            },
            stage = CareQuestStage.CHECK_IN,
            kind = CareQuestKind.DAILY_CHECKS,
            priority = if (isWeakest) 75 else 30 + ((100 - (care ?: 100)) / 10),
            missingChecks = missing,
            isWeakestPet = isWeakest
        )
    }
    return (concerns + careDates + dailyChecks).sortedWith(
        compareByDescending<CareQuest> { it.priority }
            .thenBy { it.dueOn ?: LocalDate.MAX }
            .thenBy { it.dueTime ?: LocalTime.MAX }
            .thenBy { it.petName.lowercase() }
            .thenBy { it.id }
    )
}

private fun missingChecksLabel(missing: List<LogType>): String {
    if (missing.size == DAILY_CHECK_COUNT) return "daily checks"
    val names = missing.map {
        when (it) {
            LogType.APPETITE -> "appetite"
            LogType.STOOL -> "stool"
            else -> "energy"
        }
    }
    return names.joinToString(" and ")
}

/**
 * On the last day a non-urgent concern counts (see [CONCERN_WINDOW_DAYS]), its reminder asks
 * whether the check is back to normal, so the owner logs a follow-up instead of the flag
 * simply running out. Returns (title, detail), or null to keep the usual concern wording.
 */
internal fun concernFollowUpNudge(
    card: PetCareCardState,
    sourceLog: LogEntry?,
    today: LocalDate
): Pair<String, String>? {
    if (card.isUrgent || sourceLog == null) return null
    if (sourceLog.date != today.minusDays(CONCERN_WINDOW_DAYS - 1)) return null
    val name = card.pet.name
    return when (sourceLog.type) {
        LogType.STOOL -> "Is $name's stool back to normal?" to "Log stool to check. This concern ends today."
        LogType.APPETITE -> "Is $name eating normally again?" to "Log appetite to check. This concern ends today."
        LogType.ENERGY -> "Is $name's energy back to normal?" to "Log energy to check. This concern ends today."
        else -> null
    }
}
