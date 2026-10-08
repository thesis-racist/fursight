package com.thesis.fursight.core.common.notifications

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationPermissionGateTest {

    @Test
    fun `should not request when notifications are disabled`() {
        assertFalse(
            shouldRequestNotifications(
                sdkSupportsRuntimeNotifications = true,
                osPermissionGranted = false,
                askedBefore = false,
                notificationsEnabled = false
            )
        )
    }

    @Test
    fun `should request when supported unasked and notifications enabled`() {
        assertTrue(
            shouldRequestNotifications(
                sdkSupportsRuntimeNotifications = true,
                osPermissionGranted = false,
                askedBefore = false,
                notificationsEnabled = true
            )
        )
    }

    @Test
    fun `should skip when sdk does not support runtime notifications`() {
        assertFalse(
            shouldRequestNotifications(
                sdkSupportsRuntimeNotifications = false,
                osPermissionGranted = false,
                askedBefore = false,
                notificationsEnabled = true
            )
        )
    }

    @Test
    fun `should skip when os permission already granted`() {
        assertFalse(
            shouldRequestNotifications(
                sdkSupportsRuntimeNotifications = true,
                osPermissionGranted = true,
                askedBefore = false,
                notificationsEnabled = true
            )
        )
    }

    @Test
    fun `should skip after first ask and respect local opt out`() {
        assertFalse(
            shouldRequestNotifications(
                sdkSupportsRuntimeNotifications = true,
                osPermissionGranted = false,
                askedBefore = true,
                notificationsEnabled = true
            )
        )
    }
}
