package com.thesis.fursight.core.util

import com.thesis.fursight.core.model.BreedWeightRange
import com.thesis.fursight.core.model.Species
import com.thesis.fursight.test.testPet
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Test

class PetWeightAssessmentTest {
    private val today = LocalDate.of(2026, 10, 18)
    private val adultBirthDate = today.minusYears(3)
        .atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()

    @Test
    fun `should classify adult weight against breed range`() {
        val expectedRange = BreedWeightRange(9.0, 14.0)

        assertEquals(
            PetWeightStatus.BELOW_EXPECTED_RANGE,
            assessPetWeight(testPet().copy(weightKg = 8.0, birthDateMillis = adultBirthDate), expectedRange, today)?.status
        )
        assertEquals(
            PetWeightStatus.WITHIN_EXPECTED_RANGE,
            assessPetWeight(testPet().copy(weightKg = 12.0, birthDateMillis = adultBirthDate), expectedRange, today)?.status
        )
        assertEquals(
            PetWeightStatus.ABOVE_EXPECTED_RANGE,
            assessPetWeight(testPet().copy(weightKg = 15.0, birthDateMillis = adultBirthDate), expectedRange, today)?.status
        )
    }

    @Test
    fun `should avoid applying adult range to a growing pet`() {
        val puppyBirthDate = today.minusMonths(6)
            .atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val assessment = assessPetWeight(
            testPet().copy(weightKg = 12.0, birthDateMillis = puppyBirthDate),
            BreedWeightRange(9.0, 14.0),
            today
        )

        assertEquals(PetWeightStatus.GROWING, assessment?.status)
    }

    @Test
    fun `should flag an extreme weight without a breed reference for dogs and cats`() {
        val dog = testPet().copy(weightKg = 600.0, birthDateMillis = adultBirthDate)
        val cat = testPet(species = Species.CAT).copy(weightKg = 600.0, birthDateMillis = adultBirthDate)

        assertEquals(PetWeightStatus.ABOVE_EXPECTED_RANGE, assessPetWeight(dog, null, today)?.status)
        assertEquals(PetWeightStatus.ABOVE_EXPECTED_RANGE, assessPetWeight(cat, null, today)?.status)
    }
}
