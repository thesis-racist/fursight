package com.thesis.fursight.feature.notifications.presentation.state

import com.thesis.fursight.feature.notifications.domain.model.AppNotification
import com.thesis.fursight.feature.notifications.domain.model.NotificationKind
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationInboxStateTest {
    private val zone = ZoneOffset.UTC
    private val today = LocalDate.of(2026, 11, 12)

    private fun note(id: String, createdAt: String, type: String = "DAILY_LOG", title: String = "Cardo's daily check-in", read: Boolean = false) =
        AppNotification(id, title, "msg", type, createdAt, read)

    @Test
    fun `parses both Z and offset timestamps`() {
        assertNotNull(parseCreatedAt("2026-11-12T08:00:00Z"))
        assertEquals(
            Instant.parse("2026-11-12T08:00:00Z"),
            parseCreatedAt("2026-11-12T08:00:00.000000+00:00")
        )
    }

    @Test
    fun `streak copy marks a daily log as a streak reminder`() {
        assertEquals(NotificationKind.STREAK, note("a", "2026-11-12T08:00:00Z", title = "Don't forget your care streak 🔥").kind)
        assertEquals(NotificationKind.DAILY_CHECK, note("b", "2026-11-12T08:00:00Z").kind)
        assertEquals(NotificationKind.CARE_DATE, note("c", "2026-11-12T08:00:00Z", type = "MEDICAL_DUE").kind)
        assertEquals(NotificationKind.ACCOUNT, note("d", "2026-11-12T08:00:00Z", type = "PASSWORD_CHANGED").kind)
    }

    @Test
    fun `groups newest first into today yesterday this week and earlier`() {
        val items = listOf(
            note("old", "2026-10-01T08:00:00Z"),
            note("today", "2026-11-12T07:00:00+00:00"),
            note("week", "2026-11-08T08:00:00Z"),
            note("yesterday", "2026-11-11T20:00:00Z"),
            note("today-later", "2026-11-12T09:00:00Z")
        )
        val groups = groupNotifications(items, InboxFilter.ALL, today, zone)
        assertEquals(listOf("Today", "Yesterday", "This week", "Earlier"), groups.map { it.title })
        assertEquals(listOf("today-later", "today"), groups[0].items.map { it.id })
    }

    @Test
    fun `filters by unread care and account`() {
        val items = listOf(
            note("check", "2026-11-12T08:00:00Z", read = true),
            note("due", "2026-11-12T08:00:00Z", type = "MEDICAL_DUE"),
            note("pw", "2026-11-12T08:00:00Z", type = "PASSWORD_CHANGED")
        )
        fun ids(filter: InboxFilter) = groupNotifications(items, filter, today, zone).flatMap { g -> g.items.map { it.id } }.toSet()
        assertEquals(setOf("due", "pw"), ids(InboxFilter.UNREAD))
        assertEquals(setOf("check", "due"), ids(InboxFilter.CARE))
        assertEquals(setOf("pw"), ids(InboxFilter.ACCOUNT))
        assertTrue(groupNotifications(emptyList(), InboxFilter.ALL, today, zone).isEmpty())
    }

    @Test
    fun `bundles check-ins from one run and keeps streak and care dates single`() {
        val items = listOf(
            note("due", "2026-11-12T09:10:00Z", type = "MEDICAL_DUE"),
            note("c1", "2026-11-12T08:00:30Z"),
            note("c2", "2026-11-12T08:00:20Z"),
            note("streak", "2026-11-12T08:00:15Z", title = "Keep your 4-day care streak going 🔥"),
            note("c3", "2026-11-12T08:00:10Z"),
            note("c4", "2026-11-12T08:00:00Z"),
            note("c5", "2026-11-12T07:59:50Z"),
            note("lone1", "2026-11-12T02:00:00Z"),
            note("lone2", "2026-11-12T01:59:00Z")
        )
        val entries = groupNotifications(items, InboxFilter.ALL, today, zone).single().entries
        assertEquals(
            listOf("due", "c1", "c2", "streak", "bundle-c3", "lone1", "lone2"),
            entries.map { it.key }
        )
        val bundle = entries[4] as InboxEntry.Bundle
        assertEquals(listOf("c3", "c4", "c5"), bundle.items.map { it.id })
        assertEquals(false, bundle.isRead)
    }

    @Test
    fun `bundle names stay short`() {
        assertEquals("Kobe, Leo and Snowie", bundleNames(listOf("Kobe", "Leo", "Snowie")))
        assertEquals("Kobe, Leo and 4 more", bundleNames(listOf("Kobe", "Leo", "a", "b", "c", "d")))
    }

    @Test
    fun `relative time reads naturally`() {
        val now = Instant.parse("2026-11-12T12:00:00Z")
        assertEquals("Just now", relativeTime("2026-11-12T11:59:40Z", now, zone))
        assertEquals("5m", relativeTime("2026-11-12T11:55:00Z", now, zone))
        assertEquals("3h", relativeTime("2026-11-12T09:00:00Z", now, zone))
        assertEquals("Yesterday · 8:00 PM", relativeTime("2026-11-11T20:00:00Z", now, zone))
        assertEquals("Nov 1", relativeTime("2026-11-01T08:00:00Z", now, zone))
        assertEquals("Dec 30, 2025", relativeTime("2025-12-30T08:00:00Z", now, zone))
        assertEquals("", relativeTime("not a date", now, zone))
    }

    @Test
    fun `streak card nudges only while today does not count`() {
        val atStake = InboxStreak(4, listOf("Cardo", "Mochi"), "p1")
        assertEquals("Don't forget your care streak 🔥", streakHeadline(atStake))
        assertEquals(
            "You're on 4 days. Log 2 of 3 daily checks for Cardo and Mochi today to keep it.",
            streakDetail(atStake)
        )
        val counted = InboxStreak(5, emptyList())
        assertEquals("5-day care streak 🔥", streakHeadline(counted))
        assertEquals("Start a care streak today", streakHeadline(InboxStreak(0, listOf("Cardo"), "p1")))
        assertEquals("Day 1 of your care streak 🔥", streakHeadline(InboxStreak(0, emptyList())))
    }
}
