package com.thesis.fursight.feature.dashboard.presentation.state

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeSkeletonStateTest {

    @Test
    fun `should show skeleton while all loads pending and no data`() {
        assertTrue(
            shouldShowHomeSkeleton(
                isPetsLoading = true,
                isLogsLoading = true,
                isCareLoading = true,
                hasPets = false,
                hasLogs = false,
                hasUpcomingCare = false,
                isProfileOpen = false,
            ),
        )
    }

    @Test
    fun `should keep skeleton while any load is pending and no data`() {
        assertTrue(
            shouldShowHomeSkeleton(
                isPetsLoading = false,
                isLogsLoading = true,
                isCareLoading = true,
                hasPets = false,
                hasLogs = false,
                hasUpcomingCare = false,
                isProfileOpen = false,
            ),
        )
    }

    @Test
    fun `should hide skeleton when all loads finish`() {
        assertFalse(
            shouldShowHomeSkeleton(
                isPetsLoading = false,
                isLogsLoading = false,
                isCareLoading = false,
                hasPets = false,
                hasLogs = false,
                hasUpcomingCare = false,
                isProfileOpen = false,
            ),
        )
    }

    @Test
    fun `should hide skeleton when any data is present`() {
        assertFalse(
            shouldShowHomeSkeleton(
                isPetsLoading = true,
                isLogsLoading = true,
                isCareLoading = true,
                hasPets = true,
                hasLogs = false,
                hasUpcomingCare = false,
                isProfileOpen = false,
            ),
        )
    }

    @Test
    fun `should hide skeleton when profile is open`() {
        assertTrue(
            shouldShowHomeSkeleton(
                isPetsLoading = true,
                isLogsLoading = true,
                isCareLoading = true,
                hasPets = false,
                hasLogs = false,
                hasUpcomingCare = false,
                isProfileOpen = false,
            ),
        )
        assertFalse(
            shouldShowHomeSkeleton(
                isPetsLoading = true,
                isLogsLoading = true,
                isCareLoading = true,
                hasPets = false,
                hasLogs = false,
                hasUpcomingCare = false,
                isProfileOpen = true,
            ),
        )
    }

    @Test
    fun `should hide skeleton when loads finish empty`() {
        assertFalse(
            shouldShowHomeSkeleton(
                isPetsLoading = false,
                isLogsLoading = false,
                isCareLoading = false,
                hasPets = false,
                hasLogs = false,
                hasUpcomingCare = false,
                isProfileOpen = false,
            ),
        )
    }

    @Test
    fun `should abandon skeleton once the bounded load timeout elapses`() {
        assertFalse(
            shouldShowHomeSkeleton(
                isPetsLoading = true,
                isLogsLoading = true,
                isCareLoading = true,
                hasPets = false,
                hasLogs = false,
                hasUpcomingCare = false,
                isProfileOpen = false,
                isLoadTimedOut = true,
            ),
        )
    }

    @Test
    fun `should keep skeleton before the timeout elapses`() {
        assertTrue(
            shouldShowHomeSkeleton(
                isPetsLoading = true,
                isLogsLoading = true,
                isCareLoading = true,
                hasPets = false,
                hasLogs = false,
                hasUpcomingCare = false,
                isProfileOpen = false,
                isLoadTimedOut = false,
            ),
        )
    }

    @Test
    fun `should keep skeleton when pets finished but logs and care still pending`() {
        assertTrue(
            shouldShowHomeSkeleton(
                isPetsLoading = false,
                isLogsLoading = true,
                isCareLoading = true,
                hasPets = false,
                hasLogs = false,
                hasUpcomingCare = false,
                isProfileOpen = false,
            ),
        )
    }

    @Test
    fun `should keep skeleton when only care is still pending`() {
        assertTrue(
            shouldShowHomeSkeleton(
                isPetsLoading = false,
                isLogsLoading = false,
                isCareLoading = true,
                hasPets = false,
                hasLogs = false,
                hasUpcomingCare = false,
                isProfileOpen = false,
            ),
        )
    }

    @Test
    fun `should hide skeleton when only upcoming care data is present`() {
        assertFalse(
            shouldShowHomeSkeleton(
                isPetsLoading = true,
                isLogsLoading = true,
                isCareLoading = true,
                hasPets = false,
                hasLogs = false,
                hasUpcomingCare = true,
                isProfileOpen = false,
            ),
        )
    }

    @Test
    fun `should hide skeleton on settled empty refresh even while reloading`() {
        assertFalse(
            shouldShowHomeSkeleton(
                isPetsLoading = true,
                isLogsLoading = true,
                isCareLoading = true,
                hasPets = false,
                hasLogs = false,
                hasUpcomingCare = false,
                isProfileOpen = false,
                hasLoadedPets = true,
                hasLoadedLogs = true,
                hasLoadedCare = true,
            ),
        )
    }

    @Test
    fun `should show skeleton on first load before any load completes`() {
        assertTrue(
            shouldShowHomeSkeleton(
                isPetsLoading = true,
                isLogsLoading = true,
                isCareLoading = true,
                hasPets = false,
                hasLogs = false,
                hasUpcomingCare = false,
                isProfileOpen = false,
            ),
        )
    }
}
