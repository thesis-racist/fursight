package com.thesis.fursight.feature.dashboard.presentation.state

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PetsSkeletonStateTest {

    @Test
    fun `skeleton shows while the pet load is in flight and there are no pets`() {
        assertTrue(
            shouldShowPetsSkeleton(isPetsLoading = true, hasPets = false)
        )
    }

    @Test
    fun `new account with finished load shows the empty state not a skeleton`() {
        assertFalse(
            shouldShowPetsSkeleton(isPetsLoading = false, hasPets = false)
        )
    }

    @Test
    fun `existing pets never show a skeleton even while refreshing`() {
        assertFalse(
            shouldShowPetsSkeleton(isPetsLoading = true, hasPets = true)
        )
    }

    @Test
    fun `load timeout abandons the skeleton for an empty account`() {
        assertFalse(
            shouldShowPetsSkeleton(
                isPetsLoading = true,
                hasPets = false,
                isLoadTimedOut = true
            )
        )
    }
}
