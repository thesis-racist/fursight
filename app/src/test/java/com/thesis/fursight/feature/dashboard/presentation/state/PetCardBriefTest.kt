package com.thesis.fursight.feature.dashboard.presentation.state

import com.thesis.fursight.core.model.BreedWeightRange
import com.thesis.fursight.core.model.LogType
import com.thesis.fursight.feature.dashboard.domain.model.UpcomingCare
import com.thesis.fursight.test.testLog
import com.thesis.fursight.test.testPet
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class PetCardBriefTest {
    private val today = LocalDate.of(2026, 11, 13)
    private val pet = testPet(id = "mittens", name = "Mittens")

    private fun log(id: String, type: LogType, code: String, daysAgo: Long = 0, at: Long = 100L) =
        testLog(id = id, petId = pet.id, date = today.minusDays(daysAgo), type = type,
            categoryCode = code, numericValue = null, createdAtMillis = at)

    private fun brief(vararg logs: com.thesis.fursight.core.model.LogEntry, care: List<UpcomingCare> = emptyList(),
                      range: BreedWeightRange? = null): PetCardBrief {
        val list = logs.toList()
        val card = prioritizePetsForCare(listOf(pet), list, today, care) { range }.single()
        return petCardBrief(card, list, today)
    }

    @Test
    fun `today's checks are done, off or missing from the latest log of each`() {
        val logs = listOf(
            log("a", LogType.APPETITE, "VERY_POOR"),
            log("s1", LogType.STOOL, "DIARRHEA", at = 100L),
            log("s2", LogType.STOOL, "NORMAL", at = 200L),
            log("e-old", LogType.ENERGY, "JOY", daysAgo = 1)
        )
        val checks = todayChecks(pet.id, logs, today)
        assertEquals(DailyCheckMark.OFF, checks.appetite)
        assertEquals(DailyCheckMark.DONE, checks.stool)
        assertEquals(DailyCheckMark.MISSING, checks.energy)
        assertEquals(listOf(LogType.ENERGY), checks.missing)
    }

    @Test
    fun `a concern names the check that is off`() {
        val result = brief(log("a", LogType.APPETITE, "LOW"))
        assertEquals(PetCardIcon.APPETITE, result.icon)
        assertEquals("Appetite is a little off", result.title)
    }

    @Test
    fun `blood in stool says so plainly`() {
        assertEquals("Blood in stool", brief(log("s", LogType.STOOL, "BLOOD_PRESENT")).title)
    }

    @Test
    fun `on a concern's last day the card asks for a follow-up`() {
        assertEquals(
            "Is Mittens's stool back to normal?",
            brief(log("s", LogType.STOOL, "LOOSE", daysAgo = 2)).title
        )
    }

    @Test
    fun `missing checks are counted and a full day says so`() {
        assertEquals("Daily checks to do", brief().title)
        assertEquals("2 daily checks left", brief(log("a", LogType.APPETITE, "GOOD")).title)
        val done = brief(
            log("a", LogType.APPETITE, "GOOD"),
            log("s", LogType.STOOL, "NORMAL"),
            log("e", LogType.ENERGY, "JOY")
        )
        assertEquals(PetCardIcon.DONE, done.icon)
        assertEquals("All checks done today", done.title)
    }

    @Test
    fun `care due today names the care`() {
        val care = UpcomingCare("care", pet.id, "Rabies booster", "VACCINATION", today)
        val result = brief(care = listOf(care))
        assertEquals(PetCardIcon.CARE, result.icon)
        assertEquals("Rabies booster due today", result.title)
    }

    @Test
    fun `an off weight is mentioned without a concern`() {
        val heavy = pet.copy(breed = "Beagle", weightKg = 30.0)
        val card = prioritizePetsForCare(listOf(heavy), emptyList(), today) { BreedWeightRange(9.0, 14.0) }.single()
        val result = petCardBrief(card, emptyList(), today)
        assertEquals(PetCardIcon.WEIGHT, result.icon)
        assertEquals("Weight looks high", result.title)
    }
}
