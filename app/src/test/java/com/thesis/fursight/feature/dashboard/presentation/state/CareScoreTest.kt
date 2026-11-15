package com.thesis.fursight.feature.dashboard.presentation.state

import com.thesis.fursight.core.model.LogEntry
import com.thesis.fursight.core.model.LogType
import com.thesis.fursight.core.model.Pet
import com.thesis.fursight.feature.dashboard.domain.model.UpcomingCare
import com.thesis.fursight.test.testLog
import com.thesis.fursight.test.testPet
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CareScoreTest {
    private val today = LocalDate.of(2026, 11, 11)
    private val mochi = testPet(id = "mochi", name = "Mochi")
    private val luna = testPet(id = "luna", name = "Luna")

    private fun checks(pet: Pet, date: LocalDate, count: Int = 3): List<LogEntry> =
        listOf(LogType.APPETITE to "GOOD", LogType.STOOL to "NORMAL", LogType.ENERGY to "JOY")
            .take(count)
            .map { (type, code) ->
                testLog(id = "${pet.id}-$type-$date", petId = pet.id, date = date, type = type,
                    categoryCode = code, numericValue = null)
            }

    private fun everyDay(pet: Pet, days: Int, count: Int = 3) =
        (0 until days).flatMap { checks(pet, today.minusDays(it.toLong()), count) }

    @Test
    fun `full coverage with nothing else to measure scores 100`() {
        val score = petCareScore(mochi, WellnessWindow.WEEK, everyDay(mochi, 7), emptyList(), today)

        assertEquals(100, score.coverage)
        assertNull(score.followThrough)
        assertNull(score.scheduledCare)
        assertEquals(100, score.score)
    }

    @Test
    fun `skipped days lower coverage`() {
        val score = petCareScore(mochi, WellnessWindow.WEEK, everyDay(mochi, 3), emptyList(), today)

        assertEquals(43, score.coverage) // 3 of 7 days
        assertEquals(43, score.score)
    }

    @Test
    fun `overdue care lowers the scheduled care part`() {
        val care = listOf(
            UpcomingCare("a", mochi.id, "Deworming", "DEWORMING", today.minusDays(2)),
            UpcomingCare("b", mochi.id, "Checkup", "VET_VISIT", today)
        )

        val score = petCareScore(mochi, WellnessWindow.WEEK, everyDay(mochi, 7), care, today)

        assertEquals(50, score.scheduledCare)
        assertEquals(83, score.score) // (0.5 * 100 + 0.25 * 50) / 0.75
    }

    @Test
    fun `a concern with a follow up counts as follow through`() {
        val concern = testLog(id = "concern", petId = mochi.id, date = today.minusDays(4),
            type = LogType.STOOL, categoryCode = "DIARRHEA", numericValue = null, createdAtMillis = 100L)
        val unanswered = testLog(id = "unanswered", petId = mochi.id, date = today.minusDays(5),
            type = LogType.APPETITE, categoryCode = "LOW", numericValue = 2.0, createdAtMillis = 50L)
        val followUp = LogEntry(
            id = "follow", petId = mochi.id, date = today.minusDays(3), type = LogType.STOOL,
            categoryCode = "NORMAL", note = "", createdAtMillis = 200L, respondsToLogId = "concern"
        )

        val score = petCareScore(mochi, WellnessWindow.WEEK, listOf(concern, unanswered, followUp),
            emptyList(), today)

        assertEquals(50, score.followThrough)
    }

    @Test
    fun `a fresh concern is not judged before its follow up window ends`() {
        val concern = testLog(id = "concern", petId = mochi.id, date = today,
            type = LogType.ENERGY, categoryCode = "LETHARGIC", numericValue = null)

        val score = petCareScore(mochi, WellnessWindow.WEEK, listOf(concern), emptyList(), today)

        assertNull(score.followThrough)
    }

    @Test
    fun `overall mixes the average with the weakest pet and adds a load bonus`() {
        val logs = everyDay(mochi, 7) + everyDay(luna, 7, count = 2)

        val owner = ownerCareScore(listOf(mochi, luna), WellnessWindow.WEEK, logs, emptyList(), today)!!

        assertEquals(67, owner.pets.single { it.petId == luna.id }.score)
        assertTrue(owner.isLoadBonusActive)
        assertEquals(2, owner.loadBonus)
        assertEquals(81, owner.score) // 0.7 * 83.5 + 0.3 * 67 + 2
        assertEquals(CareBand.GOOD, owner.band)
        assertEquals(4, owner.pointsToNextBand)
        assertEquals(CaretakerLoad.MULTI, owner.load)
    }

    @Test
    fun `the load bonus stays locked while any pet is below 50`() {
        val logs = everyDay(mochi, 7)

        val owner = ownerCareScore(listOf(mochi, luna), WellnessWindow.WEEK, logs, emptyList(), today)!!

        assertFalse(owner.isLoadBonusActive)
        assertEquals(0, owner.loadBonus)
        assertEquals(2, owner.maxLoadBonus)
        assertEquals(35, owner.score) // 0.7 * 50 + 0.3 * 0
        assertEquals(CareBand.FALLING_BEHIND, owner.band)
    }

    @Test
    fun `the load bonus is capped for large households`() {
        val pets = (1..6).map { testPet(id = "p$it", name = "Pet $it") }
        val logs = pets.flatMap { everyDay(it, 7) }

        val owner = ownerCareScore(pets, WellnessWindow.WEEK, logs, emptyList(), today)!!

        assertEquals(LOAD_BONUS_MAX, owner.maxLoadBonus)
        assertEquals(100, owner.score)
        assertEquals(CaretakerLoad.PACK, owner.load)
    }

    @Test
    fun `streak needs every pet to log at least two checks a day`() {
        val logs = everyDay(mochi, 5) + everyDay(luna, 3, count = 2)

        assertEquals(3, careStreak(listOf(mochi, luna), logs, today))
    }

    @Test
    fun `an unfinished today does not break the streak`() {
        val logs = (1..4).flatMap { checks(mochi, today.minusDays(it.toLong())) }

        assertEquals(4, careStreak(listOf(mochi), logs, today))
    }

    @Test
    fun `badges follow the score streak and vaccines`() {
        val pets = listOf(mochi)
        val logs = everyDay(mochi, 8)
        val owner = ownerCareScore(pets, WellnessWindow.WEEK, logs, emptyList(), today)

        val badges = earnedBadges(pets, owner, careStreak(pets, logs, today), logs, emptyList(), today)

        assertEquals(setOf(CareBadge.TOP_TIER, CareBadge.WEEK_STREAK, CareBadge.VACCINES), badges)
    }
}
