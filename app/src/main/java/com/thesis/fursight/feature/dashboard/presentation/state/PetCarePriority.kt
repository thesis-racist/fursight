package com.thesis.fursight.feature.dashboard.presentation.state

import com.thesis.fursight.core.model.BreedWeightRange
import com.thesis.fursight.core.model.LogEntry
import com.thesis.fursight.core.model.LogType
import com.thesis.fursight.core.model.Pet
import com.thesis.fursight.core.util.PetWeightAssessment
import com.thesis.fursight.core.util.PetWeightStatus
import com.thesis.fursight.core.util.assessPetWeight
import com.thesis.fursight.feature.dashboard.domain.model.UpcomingCare
import java.time.LocalDate

internal enum class CarePriority(val sectionTitle: String) {
    ATTENTION("Needs a closer look"),
    FOLLOW_UP("Care follow-up"),
    CHECK_IN("Ready for your care"),
    ON_TRACK("On track")
}

internal data class PetCareCardState(
    val pet: Pet,
    val priority: CarePriority,
    val headline: String,
    val detail: String,
    val sortScore: Int,
    val hasScheduledDueCare: Boolean = false,
    val sourceLogId: String? = null,
    val weightAssessment: PetWeightAssessment? = null,
    // Actionable guidance for an ATTENTION pet ("Needs a closer look"); null otherwise.
    val recommendation: String? = null
)

private data class CareSignal(
    val score: Int,
    val detail: String,
    val sourceLogId: String?,
    val recommendation: String
)

internal fun prioritizePetsForCare(
    pets: List<Pet>,
    logs: List<LogEntry>,
    today: LocalDate = LocalDate.now(),
    upcomingCare: List<UpcomingCare> = emptyList(),
    weightRangeForPet: (Pet) -> BreedWeightRange? = { null }
): List<PetCareCardState> {
    // A pet is only "on track" once something has been logged for it today.
    val todayByPet = logs
        .filter { it.date == today }
        .groupBy { it.petId }
    val historyByPet = logs.filter { !it.date.isAfter(today) }.groupBy { it.petId }

    return pets.map { pet ->
        val todayLogs = todayByPet[pet.id].orEmpty()
        val latestWeightLog = historyByPet[pet.id].orEmpty()
            .asSequence()
            .filter { log ->
                log.type == LogType.WEIGHT &&
                    log.date == today &&
                    log.numericValue?.let { it.isFinite() && it > 0.0 } == true
            }
            .maxWithOrNull(
                compareBy<LogEntry> { it.date }
                    .thenBy { it.createdAtMillis }
                    .thenBy { it.id }
            )
        val petForWeightAssessment = latestWeightLog?.numericValue?.let { loggedWeight ->
            pet.copy(weightKg = loggedWeight)
        } ?: pet
        val weightAssessment = assessPetWeight(petForWeightAssessment, weightRangeForPet(pet), today)
        val dueCare = upcomingCare.asSequence()
            .filter { it.petId == pet.id && !it.dueOn.isAfter(today) }
            .minWithOrNull(compareBy<UpcomingCare> { it.dueOn }.thenBy { it.id })
        val latestByType = historyByPet[pet.id].orEmpty().groupBy { it.type }.values.mapNotNull { sameType ->
            sameType.maxWithOrNull(
                compareBy<LogEntry> { it.date }
                    .thenBy { it.createdAtMillis }
                    .thenBy { it.id }
            )
        }
        val concern = latestByType.mapNotNull { log ->
            when (log.type) {
                LogType.STOOL -> when (log.categoryCode) {
                    "BLOOD_PRESENT" -> CareSignal(
                        100,
                        "The latest stool log notes blood.",
                        log.id,
                        "Blood in stool can be serious. Contact your vet soon and keep " +
                            "${pet.name} hydrated and comfortable in the meantime."
                    )
                    "DIARRHEA" -> CareSignal(
                        90,
                        "The latest stool log notes diarrhea.",
                        log.id,
                        "Make sure ${pet.name} has plenty of fresh water and a gentle diet. " +
                            "If the diarrhea lasts more than a day, check in with your vet."
                    )
                    "MUCUS_PRESENT" -> CareSignal(
                        75,
                        "The latest stool log notes mucus.",
                        log.id,
                        "Mucus can point to an upset tummy. Keep an eye on ${pet.name}'s next " +
                            "few stools and call your vet if it keeps showing up."
                    )
                    "LOOSE" -> CareSignal(
                        65,
                        "The latest stool log notes a change.",
                        log.id,
                        "Stick to ${pet.name}'s regular food and watch the next few stools. " +
                            "Reach out to your vet if things don't settle soon."
                    )
                    else -> null
                }
                LogType.APPETITE -> when (log.categoryCode) {
                    "VERY_POOR" -> CareSignal(
                        85,
                        "The latest appetite log shows very poor intake.",
                        log.id,
                        "${pet.name} has barely eaten. Offer a favourite food, keep an eye on " +
                            "water intake, and contact your vet if it continues."
                    )
                    "LOW" -> CareSignal(
                        60,
                        "The latest appetite log shows a change.",
                        log.id,
                        "Try smaller, tempting meals for ${pet.name} and keep an eye on their " +
                            "appetite over the next day."
                    )
                    else -> null
                }
                LogType.ENERGY -> when (log.categoryCode) {
                    "FEAR", "ANXIETY", "ANGER" ->
                        CareSignal(
                            50,
                            "The latest behavior log shows a change.",
                            log.id,
                            "${pet.name} seems a little off. Offer a calm, quiet space and gentle " +
                                "reassurance, and watch for any other changes."
                        )
                    else -> null
                }
                else -> null
            }
        }.maxByOrNull { it.score }
        val weightConcern = weightAssessment?.let { assessment ->
            when (assessment.status) {
                PetWeightStatus.BELOW_EXPECTED_RANGE -> CareSignal(
                    70,
                    "${pet.name}'s weight looks low for this breed.",
                    latestWeightLog?.id,
                    "${pet.name}'s weight looks low for this breed. Review meal portions and " +
                        "check with your vet if it keeps dropping."
                )
                PetWeightStatus.ABOVE_EXPECTED_RANGE -> CareSignal(
                    70,
                    if (assessment.expectedRange == null) {
                        "${pet.name}'s weight looks unusually high."
                    } else {
                        "${pet.name}'s weight looks high for this breed."
                    },
                    latestWeightLog?.id,
                    if (assessment.expectedRange == null) {
                        "${pet.name}'s weight looks unusually high. Double-check the figure, then " +
                            "review portions and daily activity with your vet."
                    } else {
                        "${pet.name}'s weight looks high for this breed. Review portions and daily " +
                            "activity, and ask your vet for a healthy target weight."
                    }
                )
                else -> null
            }
        }
        val highestConcern = listOfNotNull(concern, weightConcern).maxByOrNull { it.score }

        when {
            highestConcern != null -> PetCareCardState(
                pet = pet,
                priority = CarePriority.ATTENTION,
                headline = if (highestConcern === weightConcern) {
                    "Review ${pet.name}'s weight"
                } else {
                    "Check in on ${pet.name}"
                },
                detail = highestConcern.detail,
                sortScore = highestConcern.score,
                sourceLogId = highestConcern.sourceLogId,
                weightAssessment = weightAssessment,
                recommendation = highestConcern.recommendation
            )
            dueCare != null -> PetCareCardState(
                pet = pet,
                priority = CarePriority.FOLLOW_UP,
                headline = if (dueCare.dueOn.isBefore(today))
                    "Review ${pet.name}'s overdue care"
                else "${pet.name} has care due today",
                detail = dueCare.title,
                sortScore = if (dueCare.dueOn.isBefore(today)) 55 else 45,
                hasScheduledDueCare = true,
                weightAssessment = weightAssessment
            )
            todayLogs.isEmpty() -> PetCareCardState(
                pet = pet,
                priority = CarePriority.CHECK_IN,
                headline = "Time for ${pet.name}'s care today",
                detail = "Nothing has been logged for ${pet.name} yet today.",
                sortScore = 20,
                weightAssessment = weightAssessment
            )
            else -> PetCareCardState(
                pet = pet,
                priority = CarePriority.ON_TRACK,
                headline = "${pet.name}'s care at a glance",
                detail = "Recent logs are ready to review.",
                sortScore = 10,
                weightAssessment = weightAssessment
            )
        }
    }.sortedWith(
        compareByDescending<PetCareCardState> { it.sortScore }
            .thenBy { it.pet.name.lowercase() }
            .thenBy { it.pet.id }
    )
}
