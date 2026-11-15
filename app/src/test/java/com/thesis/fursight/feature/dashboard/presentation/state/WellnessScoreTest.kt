package com.thesis.fursight.feature.dashboard.presentation.state

import com.thesis.fursight.core.model.BreedWeightRange
import com.thesis.fursight.core.model.LogEntry
import com.thesis.fursight.core.model.LogType
import com.thesis.fursight.feature.dashboard.domain.model.UpcomingCare
import com.thesis.fursight.test.testLog
import com.thesis.fursight.test.testPet
import java.time.LocalDate
import kotlin.math.roundToInt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WellnessScoreTest {
    private val today = LocalDate.of(2026, 11, 11)
    private val pet = testPet(id = "mochi", name = "Mochi")

    /** The test pet's 8.5 kg sits inside this range, so weight is measured and scores 5. */
    private val inRange = BreedWeightRange(minimumKg = 5.0, maximumKg = 12.0)

    private fun check(type: LogType, code: String, date: LocalDate = today, id: String = "$type-$date-$code",
        createdAt: Long = 100L): LogEntry =
        testLog(id = id, petId = pet.id, date = date, type = type, categoryCode = code,
            numericValue = null, createdAtMillis = createdAt)

    private fun fullDay(date: LocalDate) = listOf(
        check(LogType.APPETITE, "GOOD", date),
        check(LogType.STOOL, "NORMAL", date),
        check(LogType.ENERGY, "JOY", date)
    )

    @Test
    fun `a full healthy day with weight and vaccines scores 100`() {
        val day = dailyWellness(pet, today, fullDay(today))

        assertEquals(100, day.score)
        assertEquals(3, day.checksLogged)
        assertFalse(day.isIncomplete)
    }

    @Test
    fun `a missing daily check earns zero and caps the day at 79`() {
        val logs = fullDay(today).filterNot { it.type == LogType.ENERGY }

        val day = dailyWellness(pet, today, logs, weightRange = inRange)

        assertEquals(80, day.points)
        assertEquals(79, day.score)
        assertTrue(day.isIncomplete)
    }

    @Test
    fun `one check caps the day at 59 and no checks give no score`() {
        val one = dailyWellness(pet, today, listOf(check(LogType.APPETITE, "GOOD")), weightRange = inRange)
        val none = dailyWellness(pet, today, emptyList())

        assertEquals(59, one.score)
        assertNull(none.score)
    }

    @Test
    fun `blood in stool caps the day at needs attention even on a full day`() {
        val logs = listOf(
            check(LogType.APPETITE, "GOOD"),
            check(LogType.STOOL, "BLOOD_PRESENT"),
            check(LogType.ENERGY, "JOY")
        )

        val day = dailyWellness(pet, today, logs)

        assertEquals(RedFlag.BLOOD_IN_STOOL, day.redFlag)
        assertEquals(39, day.score)
        assertEquals(WellnessBand.NEEDS_ATTENTION, wellnessBand(day.score!!))
        assertFalse("A red flag is a health signal, not an incomplete day", day.isIncomplete)
    }

    @Test
    fun `the latest log of the day wins for each factor`() {
        val logs = listOf(
            check(LogType.STOOL, "DIARRHEA", id = "morning", createdAt = 100L),
            check(LogType.STOOL, "NORMAL", id = "evening", createdAt = 200L),
            check(LogType.APPETITE, "GOOD"),
            check(LogType.ENERGY, "JOY")
        )

        val day = dailyWellness(pet, today, logs)

        assertNull(day.redFlag)
        assertEquals(5, day.factors[WellnessFactor.STOOL])
    }

    @Test
    fun `blood logged earlier in the day stays red after a normal stool`() {
        val logs = listOf(
            check(LogType.STOOL, "BLOOD_PRESENT", id = "morning", createdAt = 100L),
            check(LogType.STOOL, "NORMAL", id = "evening", createdAt = 200L),
            check(LogType.APPETITE, "GOOD"),
            check(LogType.ENERGY, "JOY")
        )

        val day = dailyWellness(pet, today, logs)

        assertEquals(RedFlag.BLOOD_IN_STOOL, day.redFlag)
        assertEquals(39, day.score)
        assertEquals("Points still use the latest stool", 5, day.factors[WellnessFactor.STOOL])
    }

    @Test
    fun `tired energy scores lowest and moods map to energy points`() {
        assertEquals(1, energyPoints("LETHARGIC"))
        assertEquals(2, energyPoints("FEAR"))
        assertEquals(3, energyPoints("ANXIETY"))
        assertEquals(5, energyPoints("ENERGETIC"))
    }

    @Test
    fun `weight far outside the breed range scores lower than slightly outside`() {
        val range = BreedWeightRange(minimumKg = 10.0, maximumKg = 20.0)

        assertEquals(5, weightPoints(pet, 15.0, range, today))
        assertEquals(3, weightPoints(pet, 21.0, range, today))
        assertEquals(2, weightPoints(pet, 24.0, range, today))
        assertEquals(1, weightPoints(pet, 40.0, range, today))
        assertEquals(0, weightPoints(pet, null, range, today))
    }

    @Test
    fun `a weight without a breed reference is left out instead of earning full marks`() {
        assertEquals(NOT_MEASURED, weightPoints(pet, 30.0, null, today))

        val logs = listOf(
            check(LogType.APPETITE, "LOW"),
            check(LogType.STOOL, "NORMAL"),
            check(LogType.ENERGY, "JOY")
        )
        val day = dailyWellness(pet, today, logs, weightRange = null)

        // Appetite 2 + stool 5 + energy 5 + vaccines 5 = 17 of 20, weight excluded.
        assertEquals(85, day.points)
    }

    @Test
    fun `vaccines are complete partial or none`() {
        val overdue = UpcomingCare("v", pet.id, "Rabies", "VACCINATION", today.minusDays(3))

        assertEquals(5, vaccinePoints(pet, emptyList(), emptyList(), today))
        assertEquals(3, vaccinePoints(pet, emptyList(), listOf(overdue), today))
        assertEquals(1, vaccinePoints(pet.copy(vaccinated = false), emptyList(), emptyList(), today))
        val record = testLog(id = "vax", petId = pet.id, date = today.minusDays(30), type = LogType.VACCINE,
            categoryCode = null, numericValue = null)
        assertEquals(3, vaccinePoints(pet.copy(vaccinated = false), listOf(record), emptyList(), today))
    }

    @Test
    fun `empty days are left out of the seven day window but flagged as incomplete`() {
        val logs = fullDay(today) + fullDay(today.minusDays(1))

        val week = wellnessSummary(pet, WellnessWindow.WEEK, logs, today)

        assertEquals("Two healthy days are healthy, not 29", 100, week.score)
        assertEquals(2, week.daysLogged)
        assertTrue("Few logged days still show as incomplete", week.isIncomplete)
    }

    @Test
    fun `days eight to fourteen count half in the fourteen day window`() {
        val rough = listOf(
            check(LogType.APPETITE, "LOW", today.minusDays(10)),
            check(LogType.STOOL, "NORMAL", today.minusDays(10)),
            check(LogType.ENERGY, "JOY", today.minusDays(10))
        )
        val logs = fullDay(today) + rough

        val fortnight = wellnessSummary(pet, WellnessWindow.FORTNIGHT, logs, today)
        val older = dailyWellness(pet, today.minusDays(10), logs).score!!

        // (100 * 1 + older * 0.5) / 1.5
        assertEquals(((100 + older * 0.5) / 1.5).roundToInt(), fortnight.score)
    }

    @Test
    fun `a silent fortnight has no score and counts silent days`() {
        val logs = fullDay(today.minusDays(20))

        val summary = wellnessSummary(pet, WellnessWindow.FORTNIGHT, logs, today)

        assertNull("Logs older than 14 days never count", summary.score)
        assertEquals(14, summary.silentDays)
    }

    @Test
    fun `a silent week after a logged week has no score and no false decline`() {
        val logs = (7..13).flatMap { fullDay(today.minusDays(it.toLong())) }

        val week = wellnessSummary(pet, WellnessWindow.WEEK, logs, today)

        assertNull("No logs this week means unknown, not unwell", week.score)
        assertEquals(7, week.silentDays)
        assertNull(week.trendDelta)
    }

    @Test
    fun `today summary keeps the uncapped points for the gate note`() {
        val logs = fullDay(today).filterNot { it.type == LogType.ENERGY }

        val summary = wellnessSummary(pet, WellnessWindow.TODAY, logs, today, weightRange = inRange)

        assertEquals(79, summary.score)
        assertEquals(80, summary.uncappedPoints)
        assertEquals(2, summary.checksLoggedToday)
        assertTrue(summary.isIncomplete)
    }

    @Test
    fun `mood shows health from the latest logged day, not missed days`() {
        assertEquals(PetMood.HAPPY, petMood(pet, fullDay(today), today).mood)
        assertEquals(PetMood.UNKNOWN, petMood(pet, emptyList(), today).mood)
        assertEquals(PetMood.HAPPY, petMood(pet, fullDay(today.minusDays(1)), today).mood)
        assertEquals(PetMood.UNKNOWN, petMood(pet, fullDay(today.minusDays(8)), today).mood)
        val bloodToday = listOf(check(LogType.STOOL, "BLOOD_PRESENT"))
        assertEquals(PetMood.SAD, petMood(pet, bloodToday, today).mood)
        val oneGoodCheck = listOf(check(LogType.APPETITE, "GOOD"))
        assertEquals("A half-finished day is not a sad day", PetMood.HAPPY, petMood(pet, oneGoodCheck, today).mood)
        val lowAppetite = listOf(check(LogType.APPETITE, "LOW"))
        assertEquals(PetMood.SAD, petMood(pet, lowAppetite, today).mood)
    }
}
