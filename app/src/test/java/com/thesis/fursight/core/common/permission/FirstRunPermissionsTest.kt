package com.thesis.fursight.core.common.permission

import android.Manifest
import org.junit.Assert.assertEquals
import org.junit.Test

class FirstRunPermissionsTest {
    @Test
    fun `android 13 and newer asks for notifications, location and camera`() {
        assertEquals(
            listOf(
                Manifest.permission.POST_NOTIFICATIONS,
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION,
                Manifest.permission.CAMERA
            ),
            firstRunPermissions(sdk = 33).toList()
        )
    }

    @Test
    fun `older android has no notification prompt, so it asks only location and camera`() {
        assertEquals(
            listOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION,
                Manifest.permission.CAMERA
            ),
            firstRunPermissions(sdk = 32).toList()
        )
    }
}
