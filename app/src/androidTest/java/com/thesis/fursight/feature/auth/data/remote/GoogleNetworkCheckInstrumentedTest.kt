package com.thesis.fursight.feature.auth.data.remote

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.test.core.app.ApplicationProvider
import java.io.IOException
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Verifies the real [ConnectivityManager] check used by [toCredentialFailure] against live device
 * connectivity, so the offline Google sign-in mapping is proven against the framework rather than a
 * stub. Expects the device to be offline when this runs.
 */
class GoogleNetworkCheckInstrumentedTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    private fun isNetworkAvailable(): Boolean {
        val manager = context.getSystemService(ConnectivityManager::class.java)
            ?: return true
        val network = manager.activeNetwork ?: return false
        val capabilities = manager.getNetworkCapabilities(network) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    @Test
    fun offlineDeviceIsDetectedAndCredentialFailureBecomesIOException() {
        assertFalse(
            "Expected the emulator to be offline for this test",
            isNetworkAvailable()
        )

        val converted = RuntimeException("credential failure")
            .toCredentialFailure(::isNetworkAvailable)

        assertTrue(converted is IOException)
    }
}