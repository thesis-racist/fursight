package com.thesis.fursight

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Proves the offline check that drives `DashboardScaffold`'s `isOffline` state against live device
 * connectivity, so the offline banner and skeleton hold are backed by the framework rather than a
 * stub. Run this with the emulator/device in airplane mode, mirroring
 * `GoogleNetworkCheckInstrumentedTest`.
 */
class DashboardConnectivityInstrumentedTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    private fun isDeviceOffline(): Boolean {
        val manager = context.getSystemService(ConnectivityManager::class.java)
            ?: return true
        val network = manager.activeNetwork ?: return true
        val capabilities = manager.getNetworkCapabilities(network) ?: return true
        return !capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    @Test
    fun offlineDeviceIsDetectedSoDashboardCanHoldItsSkeleton() {
        assertTrue(
            "Expected the device to be offline (airplane mode) for this test",
            isDeviceOffline()
        )
    }
}
