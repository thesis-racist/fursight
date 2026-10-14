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
    return isPetsLoading && isLogsLoading && isCareLoading
}
