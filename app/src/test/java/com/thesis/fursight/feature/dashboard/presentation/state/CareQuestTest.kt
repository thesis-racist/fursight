package com.thesis.fursight.feature.dashboard.presentation.state

import com.thesis.fursight.core.model.LogType
import com.thesis.fursight.feature.dashboard.domain.model.UpcomingCare
import com.thesis.fursight.test.testLog
import com.thesis.fursight.test.testPet
import java.time.LocalDate
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CareQuestTest {
    private val today = LocalDate.of(2026, 9, 28)
    private val bella = testPet(id = "bella", name = "Bella")
    private val luna = testPet(id = "luna", name = "Luna")

    private fun fullDay(petId: String) = listOf(LogType.APPETITE, LogType.STOOL, LogType.ENERGY).map {
        testLog(id = "$petId-$it", petId = petId, date = today, type = it,
            categoryCode = if (it == LogType.ENERGY) "JOY" else "NORMAL", numericValue = null)
    }

    @Test
    fun `quests are ranked concern, overdue, weakest pet, today, this week, then checks`() {
        val logs = listOf(testLog(id = "stool", petId = bella.id, date = today,
            type = LogType.STOOL, categoryCode = "DIARRHEA", numericValue = null))
        val cards = prioritizePetsForCare(listOf(bella, luna), logs, today)
        val care = listOf(
            UpcomingCare("soon", bella.id, "Grooming", "OTHER", today.plusDays(3)),
            UpcomingCare("late", luna.id, "Deworming", "DEWORMING", today.minusDays(3)),
            UpcomingCare("today", bella.id, "Vet visit", "VET_VISIT", today, dueTime = LocalTime.of(15, 0)),
            UpcomingCare("far", bella.id, "Booster", "VACCINATION", today.plusDays(30))
        )

        val quests = buildCareQuests(cards, care, today, logs, mapOf(bella.id to 80, luna.id to 40))

        assertEquals(
            listOf("concern_bella", "care_late", "checks_luna", "care_today", "care_soon", "checks_bella"),
            quests.map { it.id }
        )
        assertEquals("Your weakest pet · Care 40", quests.single { it.id == "checks_luna" }.detail)
        assertEquals("stool", quests.single { it.id == "concern_bella" }.sourceLogId)
        assertFalse("One diarrhea log is amber, not red", quests.single { it.id == "concern_bella" }.isUrgent)
    }

    @Test
    fun `dates more than a week away stay in the calendar only`() {
        val care = UpcomingCare("far", bella.id, "Booster", "VACCINATION", today.plusDays(8))

        val quests = buildCareQuests(prioritizePetsForCare(listOf(bella), fullDay(bella.id), today),
            listOf(care), today, fullDay(bella.id))

        assertTrue(quests.isEmpty())
    }

    @Test
    fun `normal follow up removes the concern automatically`() {
        val logs = listOf(
            testLog(id = "old", petId = bella.id, date = today.minusDays(1),
                type = LogType.STOOL, categoryCode = "DIARRHEA", createdAtMillis = 100L),
            testLog(id = "new", petId = bella.id, date = today,
                type = LogType.STOOL, categoryCode = "NORMAL", createdAtMillis = 200L)
        )

        val quests = buildCareQuests(prioritizePetsForCare(listOf(bella), logs, today), emptyList(), today, logs)

        assertFalse(quests.any { it.kind == CareQuestKind.CONCERN })
    }

    @Test
    fun `missing checks become one quest that names what is left`() {
        val logs = listOf(testLog(id = "a", petId = bella.id, date = today, type = LogType.APPETITE))

        val quest = buildCareQuests(prioritizePetsForCare(listOf(bella), logs, today), emptyList(), today, logs)
            .single()

        assertEquals(CareQuestKind.DAILY_CHECKS, quest.kind)
        assertEquals("Log Bella's stool and energy", quest.title)
        assertEquals(listOf(LogType.STOOL, LogType.ENERGY), quest.missingChecks)
        assertEquals("1 of 3 daily checks done", quest.detail)
    }

    @Test
    fun `a pet with every check done gets no checks quest`() {
        val quests = buildCareQuests(prioritizePetsForCare(listOf(bella), fullDay(bella.id), today),
            emptyList(), today, fullDay(bella.id))

        assertTrue(quests.isEmpty())
    }
}
