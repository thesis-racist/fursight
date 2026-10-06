package com.thesis.fursight.core.common.notifications

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PushDeepLinkTest {

    @Test
    fun `valid action and id parses deep link`() {
        val link = parsePushDeepLink(
            action = PUSH_REMINDER_ACTION,
            notificationId = "abc-123",
            dueOn = "2026-10-07"
        )
        assertEquals("abc-123", link?.notificationId)
        assertEquals("2026-10-07", link?.dueOn)
    }

    @Test
    fun `dueOn may be null`() {
        val link = parsePushDeepLink(
            action = PUSH_REMINDER_ACTION,
            notificationId = "abc-123",
            dueOn = null
        )
        assertNull(link?.dueOn)
    }

    @Test
    fun `blank id is rejected`() {
        assertNull(parsePushDeepLink(PUSH_REMINDER_ACTION, "   ", null))
        assertNull(parsePushDeepLink(PUSH_REMINDER_ACTION, "", null))
        assertNull(parsePushDeepLink(PUSH_REMINDER_ACTION, null, null))
    }

    @Test
    fun `id is trimmed`() {
        val link = parsePushDeepLink(PUSH_REMINDER_ACTION, "  abc-123  ", null)
        assertEquals("abc-123", link?.notificationId)
    }

    @Test
    fun `wrong or missing action is rejected`() {
        assertNull(parsePushDeepLink(null, "abc-123", null))
        assertNull(parsePushDeepLink("com.other.ACTION", "abc-123", null))
        assertTrue(parsePushDeepLink(PUSH_REMINDER_ACTION, "abc-123", null) != null)
    }
}