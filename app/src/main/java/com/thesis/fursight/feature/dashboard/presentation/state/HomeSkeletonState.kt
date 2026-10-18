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
    hasLoadedPets: Boolean = false,
    hasLoadedLogs: Boolean = false,
    hasLoadedCare: Boolean = false,
): Boolean {
    if (isProfileOpen) return false
    if (isLoadTimedOut) return false
    if (hasPets || hasLogs || hasUpcomingCare) return false
    if (hasLoadedPets && hasLoadedLogs && hasLoadedCare) return false
    return isPetsLoading || isLogsLoading || isCareLoading
}
