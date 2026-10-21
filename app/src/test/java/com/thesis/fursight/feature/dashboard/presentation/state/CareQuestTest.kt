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
    fun `carousel follows the reminders order instead of the care score`() {
        val kobe = testPet(id = "kobe", name = "Kobe")
        val cassie = testPet(id = "cassie", name = "Cassie")
        val milo = testPet(id = "milo", name = "Milo")
        val daisy = testPet(id = "daisy", name = "Daisy")
        val logs = listOf(
            testLog(id = "kobe-today", petId = kobe.id, date = today),
            testLog(id = "milo-today", petId = milo.id, date = today),
            testLog(id = "daisy-today", petId = daisy.id, date = today)
        )
        val care = listOf(
            UpcomingCare("rabies", kobe.id, "Rabies", "VACCINE", today.plusDays(30)),
            UpcomingCare("deworm", daisy.id, "Deworming", "DEWORM", today.minusDays(1))
        )
        val cards = prioritizePetsForCare(listOf(kobe, cassie, milo, daisy), logs, today, care)
        val quests = buildCareQuests(cards, care, today)

        val carousel = orderCardsByQuests(cards, quests)

        // Overdue (review) first, then coming up, then ready for care, then pets with no reminder.
        assertEquals(quests.map { it.petId }.distinct(), carousel.map { it.pet.id }.take(3))
        assertEquals(listOf("daisy", "kobe", "cassie", "milo"), carousel.map { it.pet.id })
    }

    @Test
    fun `carousel keeps care order when there are no reminders`() {
        val cards = prioritizePetsForCare(
            listOf(testPet(id = "a", name = "Alfie"), testPet(id = "b", name = "Bella")),
            listOf(testLog(id = "a1", petId = "a", date = today), testLog(id = "b1", petId = "b", date = today)),
            today
        )

        assertEquals(cards.map { it.pet.id }, orderCardsByQuests(cards, emptyList()).map { it.pet.id })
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
