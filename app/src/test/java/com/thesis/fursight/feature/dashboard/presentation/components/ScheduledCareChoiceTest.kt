package com.thesis.fursight.feature.dashboard.presentation.components

import java.time.LocalDate
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ScheduledCareChoiceTest {
    private val today = LocalDate.of(2026, 11, 13)

    @Test
    fun `completed needs a note`() {
        assertFalse(canSubmitScheduledCare(ScheduledCareChoice.COMPLETED, "  ", null, today))
        assertTrue(canSubmitScheduledCare(ScheduledCareChoice.COMPLETED, "Vet checked ears", null, today))
    }

    @Test
    fun `not done needs a note and a date from today on`() {
        assertFalse(canSubmitScheduledCare(ScheduledCareChoice.NOT_DONE, "Clinic closed", null, today))
        assertFalse(
            canSubmitScheduledCare(ScheduledCareChoice.NOT_DONE, "Clinic closed", today.minusDays(1), today)
        )
        assertTrue(canSubmitScheduledCare(ScheduledCareChoice.NOT_DONE, "Clinic closed", today, today))
    }

    @Test
    fun `remove needs no note or date, only the confirmation dialog`() {
        assertTrue(canSubmitScheduledCare(ScheduledCareChoice.REMOVE, "", null, today))
    }

    @Test
    fun `a note over the limit cannot be saved`() {
        assertFalse(canSubmitScheduledCare(ScheduledCareChoice.COMPLETED, "a".repeat(1_201), null, today))
    }
}
