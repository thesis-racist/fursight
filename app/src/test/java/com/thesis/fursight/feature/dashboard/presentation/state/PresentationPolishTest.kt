package com.thesis.fursight.feature.dashboard.presentation.state

import com.thesis.fursight.core.model.LogType
import com.thesis.fursight.feature.chatbot.presentation.components.replyScopeLabel
import com.thesis.fursight.feature.dashboard.presentation.components.carouselIndexFor
import com.thesis.fursight.feature.notifications.presentation.state.inboxCountLabel
import com.thesis.fursight.test.testLog
import com.thesis.fursight.test.testPet
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PresentationPolishTest {
    private val today = LocalDate.of(2026, 11, 13)

    @Test
    fun `the carousel stays on the same pet when the order changes`() {
        val cards = prioritizePetsForCare(
            listOf(testPet(id = "a", name = "Amy"), testPet(id = "b", name = "Bo")),
            emptyList(),
            today
        )
        assertEquals(cards.indexOfFirst { it.pet.id == "b" }, carouselIndexFor(cards, "b"))
        assertEquals(cards.indexOfFirst { it.pet.id == "b" }, carouselIndexFor(cards.reversed().reversed(), "b"))
        assertEquals(1, carouselIndexFor(cards.reversed(), cards.first().pet.id))
        assertEquals(0, carouselIndexFor(cards, "gone"))
        assertEquals(0, carouselIndexFor(cards, null))
    }

    @Test
    fun `inbox counts at the page size read 99 plus`() {
        assertEquals("7", inboxCountLabel(7))
        assertEquals("99", inboxCountLabel(99))
        assertEquals("99+", inboxCountLabel(100))
    }

    @Test
    fun `a reply about named pets says which pets`() {
        assertEquals("General guidance", replyScopeLabel(emptyList()))
        assertEquals("About Cassie", replyScopeLabel(listOf("Cassie")))
        assertEquals("About Cassie and Leo", replyScopeLabel(listOf("Cassie", "Leo")))
        assertEquals("About Cassie, Leo and 1 more", replyScopeLabel(listOf("Cassie", "Leo", "Kobe")))
    }

    @Test
    fun `a concern on its last day asks whether the check is back to normal`() {
        val pet = testPet(id = "leo", name = "Leo")
        val loose = testLog(id = "loose", petId = "leo", date = today.minusDays(2),
            type = LogType.STOOL, categoryCode = "LOOSE")
        val card = prioritizePetsForCare(listOf(pet), listOf(loose), today).single()

        val quest = buildCareQuests(listOf(card), emptyList(), today, listOf(loose))
            .single { it.kind == CareQuestKind.CONCERN }

        assertEquals("Is Leo's stool back to normal?", quest.title)
        assertTrue(quest.isFollowUpNudge)
    }

    @Test
    fun `a fresh or urgent concern keeps its usual wording`() {
        val pet = testPet(id = "leo", name = "Leo")
        val fresh = testLog(id = "loose", petId = "leo", date = today,
            type = LogType.STOOL, categoryCode = "LOOSE")
        val freshCard = prioritizePetsForCare(listOf(pet), listOf(fresh), today).single()
        assertNull(concernFollowUpNudge(freshCard, fresh, today))

        val blood = testLog(id = "blood", petId = "leo", date = today.minusDays(2),
            type = LogType.STOOL, categoryCode = "BLOOD_PRESENT")
        val bloodCard = prioritizePetsForCare(listOf(pet), listOf(blood), today).single()
        assertNull(concernFollowUpNudge(bloodCard, blood, today))
        assertFalse(
            buildCareQuests(listOf(bloodCard), emptyList(), today, listOf(blood))
                .single { it.kind == CareQuestKind.CONCERN }.isFollowUpNudge
        )
    }
}
