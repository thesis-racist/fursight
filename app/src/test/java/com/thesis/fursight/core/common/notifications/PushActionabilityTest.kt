package com.thesis.fursight.core.common.notifications

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PushActionabilityTest {
    private val today = LocalDate.of(2026, 10, 6)

    @Test
    fun `should show overdue medical due`() {
        assertTrue(isActionablePush("MEDICAL_DUE", "2026-10-05", today))
    }

    @Test
    fun `should show due today medical due`() {
        assertTrue(isActionablePush("MEDICAL_DUE", "2026-10-06", today))
    }

    @Test
    fun `should suppress future and seven day leads`() {
        assertFalse(isActionablePush("MEDICAL_DUE", "2026-10-07", today))
        assertFalse(isActionablePush("MEDICAL_DUE", "2026-10-13", today))
    }

    @Test
    fun `should suppress missing malformed and wrong types`() {
        assertFalse(isActionablePush("MEDICAL_DUE", null, today))
        assertFalse(isActionablePush("MEDICAL_DUE", "not-a-date", today))
        assertFalse(isActionablePush("OTHER", "2026-10-06", today))
        assertFalse(isActionablePush(null, "2026-10-06", today))
    }

    @Test
    fun `should show overdue daily log due`() {
        assertTrue(isActionablePush("DAILY_LOG", "2026-10-05", today))
    }

    @Test
    fun `should show due today daily log due`() {
        assertTrue(isActionablePush("DAILY_LOG", "2026-10-06", today))
    }

    @Test
    fun `should suppress future and seven day leads for daily log`() {
        assertFalse(isActionablePush("DAILY_LOG", "2026-10-07", today))
        assertFalse(isActionablePush("DAILY_LOG", "2026-10-13", today))
    }

    @Test
    fun `should suppress missing malformed and wrong types for daily log`() {
        assertFalse(isActionablePush("DAILY_LOG", null, today))
        assertFalse(isActionablePush("DAILY_LOG", "not-a-date", today))
        assertFalse(isActionablePush("OTHER", "2026-10-06", today))
        assertFalse(isActionablePush(null, "2026-10-06", today))
    }

    @Test
    fun `should use server tag format`() {
        assertEquals("medical_due_abc-123", pushNotificationTag("abc-123"))
    }
}

