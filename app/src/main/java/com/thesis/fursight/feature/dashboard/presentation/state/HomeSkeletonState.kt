package com.thesis.fursight.feature.dashboard.presentation.state

internal fun shouldShowHomeSkeleton(
    isPetsLoading: Boolean,
    isLogsLoading: Boolean,
    isCareLoading: Boolean,
    hasPets: Boolean,
    hasLogs: Boolean,
    hasUpcomingCare: Boolean,
    isProfileOpen: Boolean,
    isLoadTimedOut: Boolean = false,
): Boolean {
    if (isProfileOpen) return false
    if (isLoadTimedOut) return false
    if (hasPets || hasLogs || hasUpcomingCare) return false
    return isPetsLoading || isLogsLoading || isCareLoading
}

/**
 * Pets and Calendar tabs depend only on the pet list. A brand-new account has no pets, so an
 * empty list must never be read as "still loading": the skeleton shows only while the pet load is
 * genuinely in flight, and gives way to the empty state once it finishes or the shared load
 * timeout elapses.
 */
internal fun shouldShowPetsSkeleton(
    isPetsLoading: Boolean,
    hasPets: Boolean,
    isLoadTimedOut: Boolean = false,
): Boolean = isPetsLoading && !hasPets && !isLoadTimedOut
