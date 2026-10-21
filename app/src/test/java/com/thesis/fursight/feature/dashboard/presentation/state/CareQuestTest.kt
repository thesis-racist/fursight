package com.thesis.fursight.feature.dashboard.presentation.state

import com.thesis.fursight.core.model.LogType
import com.thesis.fursight.feature.dashboard.domain.model.UpcomingCare
import com.thesis.fursight.test.testLog
import com.thesis.fursight.test.testPet
import java.time.LocalDate
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class CareQuestTest {
    private val today = LocalDate.of(2026, 9, 28)

    @Test
    fun `dated care and recent health hints are ordered by what needs review`() {
        val pet = testPet(id = "bella", name = "Bella")
        val cards = prioritizePetsForCare(
            listOf(pet),
            listOf(testLog(id = "stool", petId = pet.id, date = today,
                type = LogType.STOOL, categoryCode = "DIARRHEA")),
            today
        )
        val dueTime = LocalTime.of(15, 30)
        val care = UpcomingCare("vaccine", pet.id, "Vaccine review", "VACCINE",
            today.plusDays(14), dueTime = dueTime)

        val quests = buildCareQuests(cards, listOf(care), today)

        assertEquals(listOf(CareQuestStage.REVIEW, CareQuestStage.UPCOMING), quests.map { it.stage })
        assertEquals(listOf(false, true), quests.map { it.isScheduled })
        assertEquals(dueTime, quests.last().dueTime)
    }

    @Test
    fun `normal follow up removes the suggested concern automatically`() {
        val pet = testPet(id = "bella", name = "Bella")
        val logs = listOf(
            testLog(id = "old", petId = pet.id, date = today.minusDays(1),
                type = LogType.STOOL, categoryCode = "DIARRHEA", createdAtMillis = 100L),
            testLog(id = "new", petId = pet.id, date = today,
                type = LogType.STOOL, categoryCode = "NORMAL", createdAtMillis = 200L)
        )

        val quests = buildCareQuests(prioritizePetsForCare(listOf(pet), logs, today), emptyList(), today)

        assertFalse(quests.any { it.stage == CareQuestStage.REVIEW })
    }

    @Test
    fun `pet with nothing logged today gets a log today's care suggestion`() {
        val pet = testPet(id = "bella", name = "Bella")
        val logs = listOf(testLog(id = "yesterday", petId = pet.id, date = today.minusDays(1)))

        val quest = buildCareQuests(prioritizePetsForCare(listOf(pet), logs, today), emptyList(), today).single()

        assertEquals(CareQuestStage.CHECK_IN, quest.stage)
        assertEquals("Log today's care", quest.title)
    }

    @Test
    fun `dated vaccine care appears once without a profile follow up`() {
        val pet = testPet(id = "bella", name = "Bella").copy(vaccinated = false)
        val care = UpcomingCare("vaccine", pet.id, "Vaccine review", "VACCINE", today)
        val cards = prioritizePetsForCare(listOf(pet), emptyList(), today, listOf(care))

        val quests = buildCareQuests(cards, listOf(care), today)

        assertEquals(1, quests.size)
        assertEquals(CareQuestStage.TODAY, quests.single().stage)
    }
}
