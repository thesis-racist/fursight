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
    CHECK_IN("Ready for a check-in"),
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
    val weightAssessment: PetWeightAssessment? = null
)

private data class CareSignal(val score: Int, val detail: String, val sourceLogId: String?)

internal fun prioritizePetsForCare(
    pets: List<Pet>,
    logs: List<LogEntry>,
    today: LocalDate = LocalDate.now(),
    upcomingCare: List<UpcomingCare> = emptyList(),
    weightRangeForPet: (Pet) -> BreedWeightRange? = { null }
): List<PetCareCardState> {
    val recentByPet = logs
        .filter { !it.date.isBefore(today.minusDays(7)) && !it.date.isAfter(today) }
        .groupBy { it.petId }
    val historyByPet = logs.filter { !it.date.isAfter(today) }.groupBy { it.petId }

    return pets.map { pet ->
        val recentLogs = recentByPet[pet.id].orEmpty()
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
                    "BLOOD_PRESENT" -> CareSignal(100, "The latest stool log notes blood.", log.id)
                    "DIARRHEA" -> CareSignal(90, "The latest stool log notes diarrhea.", log.id)
                    "MUCUS_PRESENT" -> CareSignal(75, "The latest stool log notes mucus.", log.id)
                    "LOOSE" -> CareSignal(65, "The latest stool log notes a change.", log.id)
                    else -> null
                }
                LogType.APPETITE -> when (log.categoryCode) {
                    "VERY_POOR" -> CareSignal(85, "The latest appetite log shows very poor intake.", log.id)
                    "LOW" -> CareSignal(60, "The latest appetite log shows a change.", log.id)
                    else -> null
                }
                LogType.ENERGY -> when (log.categoryCode) {
                    "FEAR", "ANXIETY", "ANGER" ->
                        CareSignal(50, "The latest behavior log shows a change.", log.id)
                    else -> null
                }
                else -> null
            }
        }.maxByOrNull { it.score }
        val weightConcern = weightAssessment?.let { assessment ->
            when (assessment.status) {
                PetWeightStatus.BELOW_EXPECTED_RANGE -> CareSignal(
                    70,
                    "${pet.name}'s recorded weight is below the typical range for this breed and age.",
                    latestWeightLog?.id
                )
                PetWeightStatus.ABOVE_EXPECTED_RANGE -> CareSignal(
                    70,
                    if (assessment.expectedRange == null) {
                        "${pet.name}'s recorded weight is unusually high for a ${pet.species.name.lowercase()}."
                    } else {
                        "${pet.name}'s recorded weight is above the typical range for this breed and age."
                    },
                    latestWeightLog?.id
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
                weightAssessment = weightAssessment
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
            recentLogs.isEmpty() -> PetCareCardState(
                pet = pet,
                priority = CarePriority.CHECK_IN,
                headline = "Time for ${pet.name}'s check-in",
                detail = "No health updates were logged in the past week.",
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
