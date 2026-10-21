package com.thesis.fursight.feature.dashboard.presentation.state

import com.thesis.fursight.feature.dashboard.domain.model.UpcomingCare
import java.time.LocalDate
import java.time.LocalTime

internal enum class CareQuestStage {
    REVIEW,
    TODAY,
    UPCOMING,
    CHECK_IN
}

internal data class CareQuest(
    val id: String,
    val petId: String,
    val petName: String,
    val title: String,
    val detail: String,
    val stage: CareQuestStage,
    val dueOn: LocalDate? = null,
    val isScheduled: Boolean,
    val dueTime: LocalTime? = null
)

/**
 * Orders the Home pet carousel to match the Reminders card: pets appear in the order of
 * their first reminder, and pets without reminders keep their care-priority order after them.
 */
internal fun orderCardsByQuests(
    cards: List<PetCareCardState>,
    quests: List<CareQuest>
): List<PetCareCardState> {
    val rankByPet = quests.map { it.petId }.distinct().withIndex().associate { (rank, petId) -> petId to rank }
    return cards.sortedBy { rankByPet[it.pet.id] ?: Int.MAX_VALUE }
}

internal fun buildCareQuests(
    cards: List<PetCareCardState>,
    upcomingCare: List<UpcomingCare>,
    today: LocalDate
): List<CareQuest> {
    val namesById = cards.associate { it.pet.id to it.pet.name }
    val scheduled = upcomingCare.mapNotNull { care ->
        val petName = namesById[care.petId] ?: return@mapNotNull null
        val stage = when {
            care.dueOn.isBefore(today) -> CareQuestStage.REVIEW
            care.dueOn == today -> CareQuestStage.TODAY
            else -> CareQuestStage.UPCOMING
        }
        CareQuest(
            id = "care_${care.id}",
            petId = care.petId,
            petName = petName,
            title = care.title,
            detail = if (care.dueOn.isBefore(today)) "Overdue care date" else "Scheduled care date",
            stage = stage,
            dueOn = care.dueOn,
            isScheduled = true,
            dueTime = care.dueTime
        )
    }
    val suggested = cards.mapNotNull { card ->
        if (card.priority == CarePriority.ON_TRACK) return@mapNotNull null
        if (card.hasScheduledDueCare) return@mapNotNull null
        val hasDatedVaccineCare = upcomingCare.any {
            it.petId == card.pet.id &&
                (it.recordType.contains("vaccine", ignoreCase = true) ||
                    it.title.contains("vaccine", ignoreCase = true))
        }
        if (card.priority == CarePriority.FOLLOW_UP && hasDatedVaccineCare) return@mapNotNull null
        CareQuest(
            id = "hint_${card.pet.id}",
            petId = card.pet.id,
            petName = card.pet.name,
            title = when (card.priority) {
                CarePriority.ATTENTION -> "Check in after a recent update"
                CarePriority.FOLLOW_UP -> "Review vaccine status"
                CarePriority.CHECK_IN -> "Log today's care"
                CarePriority.ON_TRACK -> error("On-track pets do not create care quests")
            },
            detail = card.detail,
            stage = when (card.priority) {
                CarePriority.ATTENTION, CarePriority.FOLLOW_UP -> CareQuestStage.REVIEW
                CarePriority.CHECK_IN -> CareQuestStage.CHECK_IN
                CarePriority.ON_TRACK -> error("On-track pets do not create care quests")
            },
            isScheduled = false
        )
    }
    return (scheduled + suggested).sortedWith(
        compareBy<CareQuest> { it.stage.ordinal }
            .thenBy { it.dueOn ?: LocalDate.MAX }
            .thenBy { it.petName.lowercase() }
            .thenBy { it.id }
    )
}
