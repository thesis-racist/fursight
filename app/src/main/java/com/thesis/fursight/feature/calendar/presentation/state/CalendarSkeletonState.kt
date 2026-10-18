package com.thesis.fursight.feature.calendar.presentation.state

internal fun shouldShowCalendarSkeleton(
    isPetsLoading: Boolean,
    isLogsLoading: Boolean,
    isCareLoading: Boolean,
    hasPets: Boolean,
    hasLogs: Boolean,
    hasUpcomingCare: Boolean,
    isLoadTimedOut: Boolean = false,
    hasLoadedPets: Boolean = false,
    hasLoadedLogs: Boolean = false,
    hasLoadedCare: Boolean = false,
): Boolean {
    if (isLoadTimedOut) return false
    if (hasPets || hasLogs || hasUpcomingCare) return false
    if (hasLoadedPets && hasLoadedLogs && hasLoadedCare) return false
    return isPetsLoading || isLogsLoading || isCareLoading
}
