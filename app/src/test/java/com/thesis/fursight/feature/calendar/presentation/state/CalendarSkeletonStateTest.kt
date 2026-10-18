package com.thesis.fursight.feature.calendar.presentation.state

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CalendarSkeletonStateTest {

    @Test
    fun `should show skeleton while all loads pending and no data`() {
        assertTrue(
            shouldShowCalendarSkeleton(
                isPetsLoading = true,
                isLogsLoading = true,
                isCareLoading = true,
                hasPets = false,
                hasLogs = false,
                hasUpcomingCare = false,
            ),
        )
    }

    @Test
    fun `should hide skeleton when all loads finish empty`() {
        assertFalse(
            shouldShowCalendarSkeleton(
                isPetsLoading = false,
                isLogsLoading = false,
                isCareLoading = false,
                hasPets = false,
                hasLogs = false,
                hasUpcomingCare = false,
            ),
        )
    }

    @Test
    fun `should hide skeleton when any data is present`() {
        assertFalse(
            shouldShowCalendarSkeleton(
                isPetsLoading = true,
                isLogsLoading = true,
                isCareLoading = true,
                hasPets = true,
                hasLogs = false,
                hasUpcomingCare = false,
            ),
        )
    }

    @Test
    fun `should abandon skeleton once the bounded load timeout elapses`() {
        assertFalse(
            shouldShowCalendarSkeleton(
                isPetsLoading = true,
                isLogsLoading = true,
                isCareLoading = true,
                hasPets = false,
                hasLogs = false,
                hasUpcomingCare = false,
                isLoadTimedOut = true,
            ),
        )
    }

    @Test
    fun `should hide skeleton on settled empty refresh even while reloading`() {
        assertFalse(
            shouldShowCalendarSkeleton(
                isPetsLoading = true,
                isLogsLoading = true,
                isCareLoading = true,
                hasPets = false,
                hasLogs = false,
                hasUpcomingCare = false,
                hasLoadedPets = true,
                hasLoadedLogs = true,
                hasLoadedCare = true,
            ),
        )
    }

    @Test
    fun `should show skeleton on first load before any load completes`() {
        assertTrue(
            shouldShowCalendarSkeleton(
                isPetsLoading = true,
                isLogsLoading = true,
                isCareLoading = true,
                hasPets = false,
                hasLogs = false,
                hasUpcomingCare = false,
            ),
        )
    }
}
