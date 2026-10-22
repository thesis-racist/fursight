package com.thesis.fursight.core.util

import com.thesis.fursight.core.model.BreedWeightRange
import com.thesis.fursight.core.model.Pet
import com.thesis.fursight.core.model.Species
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

enum class PetWeightStatus {
    BELOW_EXPECTED_RANGE,
    WITHIN_EXPECTED_RANGE,
    ABOVE_EXPECTED_RANGE,
    GROWING,
    NO_REFERENCE
}

data class PetWeightAssessment(
    val status: PetWeightStatus,
    val expectedRange: BreedWeightRange? = null
)

fun assessPetWeight(
    pet: Pet,
    expectedRange: BreedWeightRange?,
    today: LocalDate
): PetWeightAssessment? {
    val weight = pet.weightKg?.takeIf { it.isFinite() && it > 0 } ?: return null
    if (pet.birthDateMillis <= 0L) return null
    val ageMonths = ChronoUnit.MONTHS.between(
        Instant.ofEpochMilli(pet.birthDateMillis)
            .atZone(ZoneId.systemDefault())
            .toLocalDate(),
        today
    )

    if (expectedRange == null || expectedRange.minimumKg <= 0 ||
        expectedRange.maximumKg < expectedRange.minimumKg) {
        val extremeUpperBound = when (pet.species) {
            Species.DOG -> 100.0
            Species.CAT -> 20.0
        }
        return if (weight > extremeUpperBound) {
            PetWeightAssessment(PetWeightStatus.ABOVE_EXPECTED_RANGE)
        } else {
            PetWeightAssessment(PetWeightStatus.NO_REFERENCE)
        }
    }

    if (ageMonths < 12) {
        return if (weight > expectedRange.maximumKg) {
            PetWeightAssessment(PetWeightStatus.ABOVE_EXPECTED_RANGE, expectedRange)
        } else {
            PetWeightAssessment(PetWeightStatus.GROWING, expectedRange)
        }
    }

    val status = when {
        weight < expectedRange.minimumKg -> PetWeightStatus.BELOW_EXPECTED_RANGE
        weight > expectedRange.maximumKg -> PetWeightStatus.ABOVE_EXPECTED_RANGE
        else -> PetWeightStatus.WITHIN_EXPECTED_RANGE
    }
    return PetWeightAssessment(status, expectedRange)
}
