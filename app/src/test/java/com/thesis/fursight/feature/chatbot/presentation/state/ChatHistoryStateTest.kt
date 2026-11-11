package com.thesis.fursight.feature.chatbot.presentation.state

import com.thesis.fursight.feature.chatbot.domain.model.ChatConversation
import com.thesis.fursight.test.testPet
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class ChatHistoryStateTest {
    private val zone = ZoneId.of("Asia/Manila")
    private val today = LocalDate.of(2026, 11, 11)
    private val maya = testPet(id = "maya", name = "Maya")
    private val snowie = testPet(id = "snowie", name = "Snowie")
    private val names = mapOf("maya" to "Maya", "snowie" to "Snowie")

    private fun chat(
        id: String,
        at: String,
        pets: List<String> = emptyList(),
        title: String = "Question $id",
        preview: String? = null
    ) = ChatConversation(id, title, at, petIds = pets, preview = preview)

    @Test
    fun `supabase offset timestamps are read in the local zone`() {
        // 2026-11-10 23:30 UTC is already 11 November in Manila (UTC+8).
        val time = conversationTime("2026-11-10T23:30:00.123456+00:00", zone)

        assertNotNull(time)
        assertEquals(today, time!!.toLocalDate())
        assertEquals(today, conversationTime("2026-11-10T23:30:00Z", zone)!!.toLocalDate())
    }

    @Test
    fun `filter options list all, general and pets by how often they come up`() {
        val conversations = listOf(
            chat("1", "2026-11-11T01:00:00+00:00", listOf("maya")),
            chat("2", "2026-11-11T02:00:00+00:00", listOf("maya", "snowie")),
            chat("3", "2026-11-11T03:00:00+00:00")
        )

        val options = chatHistoryFilterOptions(conversations, listOf(snowie, maya, testPet(id = "kobe", name = "Kobe")))

        assertEquals(listOf("All", "General", "Maya", "Snowie"), options.map { it.label })
        assertEquals(listOf(3, 1, 2, 1), options.map { it.count })
    }

    @Test
    fun `a pet filter keeps every conversation that included that pet`() {
        val conversations = listOf(
            chat("1", "2026-11-11T01:00:00+00:00", listOf("maya")),
            chat("2", "2026-11-11T02:00:00+00:00", listOf("maya", "snowie")),
            chat("3", "2026-11-11T03:00:00+00:00")
        )

        assertEquals(listOf("1", "2"),
            filterConversations(conversations, ChatHistoryFilter.ForPet("maya"), "", names).map { it.id })
        assertEquals(listOf("3"),
            filterConversations(conversations, ChatHistoryFilter.General, "", names).map { it.id })
    }

    @Test
    fun `search matches title, reply preview and pet names`() {
        val conversations = listOf(
            chat("1", "2026-11-11T01:00:00+00:00", title = "Vaccine schedule"),
            chat("2", "2026-11-11T02:00:00+00:00", preview = "Offer fresh water often."),
            chat("3", "2026-11-11T03:00:00+00:00", listOf("snowie"))
        )

        assertEquals(listOf("1"), filterConversations(conversations, ChatHistoryFilter.All, "vaccine", names).map { it.id })
        assertEquals(listOf("2"), filterConversations(conversations, ChatHistoryFilter.All, "WATER", names).map { it.id })
        assertEquals(listOf("3"), filterConversations(conversations, ChatHistoryFilter.All, "snow", names).map { it.id })
    }

    @Test
    fun `conversations group as today, yesterday, previous 7 days and months`() {
        val conversations = listOf(
            chat("old", "2026-09-02T04:00:00+00:00"),
            chat("today", "2026-11-11T04:00:00+00:00"),
            chat("week", "2026-11-06T04:00:00+00:00"),
            chat("yesterday", "2026-11-10T04:00:00+00:00"),
            chat("october", "2026-10-21T04:00:00+00:00")
        )

        val groups = groupConversations(conversations, today, zone, Locale.US)

        assertEquals(
            listOf("Today", "Yesterday", "Previous 7 days", "October 2026", "September 2026"),
            groups.map { it.title }
        )
        assertEquals(listOf("today"), groups.first().conversations.map { it.id })
    }

    @Test
    fun `time labels shorten with recency and keep the year when it differs`() {
        assertEquals("12:00 PM", conversationTimeLabel("2026-11-11T04:00:00+00:00", today, zone, Locale.US))
        assertEquals("Yesterday", conversationTimeLabel("2026-11-10T04:00:00+00:00", today, zone, Locale.US))
        assertEquals("Fri", conversationTimeLabel("2026-11-06T04:00:00+00:00", today, zone, Locale.US))
        assertEquals("Oct 21", conversationTimeLabel("2026-10-21T04:00:00+00:00", today, zone, Locale.US))
        assertEquals("Dec 30, 2025", conversationTimeLabel("2025-12-30T04:00:00+00:00", today, zone, Locale.US))
        assertEquals("", conversationTimeLabel("not a date", today, zone, Locale.US))
    }

    @Test
    fun `pet labels stay short for many pets`() {
        val many = mapOf("a" to "Maya", "b" to "Snowie", "c" to "Kobe", "d" to "Leo")

        assertEquals(null, conversationPetLabel(emptyList(), many))
        assertEquals("Maya", conversationPetLabel(listOf("a"), many))
        assertEquals("Maya & Snowie", conversationPetLabel(listOf("a", "b"), many))
        assertEquals("Maya, Snowie +2", conversationPetLabel(listOf("a", "b", "c", "d"), many))
    }
}
