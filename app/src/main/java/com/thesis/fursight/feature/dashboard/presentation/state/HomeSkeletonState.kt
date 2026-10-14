package com.thesis.fursight.feature.dashboard.presentation.state

internal fun shouldShowHomeSkeleton(
    isPetsLoading: Boolean,
    isLogsLoading: Boolean,
    isCareLoading: Boolean,
    hasPets: Boolean,
    hasLogs: Boolean,
    hasUpcomingCare: Boolean,
    isProfileOpen: Boolean,
): Boolean {
    if (isProfileOpen) return false
    if (hasPets || hasLogs || hasUpcomingCare) return false
    return isPetsLoading && isLogsLoading && isCareLoading
}
