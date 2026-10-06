package com.thesis.fursight.core.common.notifications

fun shouldRequestNotifications(
    sdkSupportsRuntimeNotifications: Boolean,
    osPermissionGranted: Boolean,
    askedBefore: Boolean,
    notificationsEnabled: Boolean,
    remindersEnabled: Boolean
): Boolean {
    if (!sdkSupportsRuntimeNotifications) return false
    if (osPermissionGranted) return false
    if (askedBefore) return false
    return notificationsEnabled || remindersEnabled
}