package com.thesis.fursight.feature.dashboard.domain.model

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class CareFollowUpUpdateTest {
    private val today = LocalDate.of(2026, 10, 7)

    @Test
    fun `completed care has no replacement date`() {
        val update = update(CareFollowUpAction.COMPLETED)

        assertEquals(null, update.nextDueOn)
        assertThrows(IllegalArgumentException::class.java) {
            update(CareFollowUpAction.COMPLETED, today.plusDays(1))
        }
    }

    @Test
    fun `not done care requires a new date from today onward`() {
        assertEquals(today.plusDays(1),
            update(CareFollowUpAction.RESCHEDULED, today.plusDays(1)).nextDueOn)
        assertThrows(IllegalArgumentException::class.java) {
            update(CareFollowUpAction.RESCHEDULED)
        }
        assertThrows(IllegalArgumentException::class.java) {
            update(CareFollowUpAction.RESCHEDULED, today.minusDays(1))
        }
    }

    private fun update(action: CareFollowUpAction, nextDate: LocalDate? = null) =
        CareFollowUpUpdate(
            careId = "care-1",
            action = action,
            outcome = "Follow-up outcome",
            scheduledDueOn = today,
            loggedOn = today,
            nextDueOn = nextDate
        )
}
