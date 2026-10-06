package com.thesis.fursight.core.common.notifications

import io.github.jan.supabase.auth.Auth
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertTrue
import org.junit.Test

class DefaultPushDeviceRepositoryTest {
    private val validToken = "f".repeat(64)

    private fun repository(
        loggedIn: Boolean = true,
        token: String? = validToken,
        registerResult: Result<String> = Result.success("registration-id")
    ): Triple<DefaultPushDeviceRepository, SupabasePushDeviceDataSource, InstallationIdStore> {
        val auth = mockk<Auth>()
        every { auth.currentUserOrNull() } returns if (loggedIn) mockk() else null
        val store = mockk<InstallationIdStore>()
        coEvery { store.getOrCreate() } returns "installation-id"
        coEvery { store.peek() } returns "installation-id"
        val dataSource = mockk<SupabasePushDeviceDataSource>()
        coEvery { dataSource.registerDevice(any(), any(), any()) } returns registerResult
        coEvery { dataSource.unregisterDevice(any()) } returns Result.success(true)
        val repository = DefaultPushDeviceRepository(
            auth = auth,
            installationStore = store,
            dataSource = dataSource,
            tokenProvider = { token },
            appVersionProvider = { "1.0" }
        )
        return Triple(repository, dataSource, store)
    }

    @Test
    fun `should skip registration when logged out`() = runTest {
        val (repository, dataSource, _) = repository(loggedIn = false)

        val result = repository.syncCurrentToken()

        assertTrue(result.isSuccess)
        coVerify(exactly = 0) { dataSource.registerDevice(any(), any(), any()) }
    }

    @Test
    fun `should skip invalid token without calling rpc`() = runTest {
        val (repository, dataSource, _) = repository(token = "short")

        val result = repository.syncCurrentToken()

        assertTrue(result.isSuccess)
        coVerify(exactly = 0) { dataSource.registerDevice(any(), any(), any()) }
    }

    @Test
    fun `should not duplicate registration for same token`() = runTest {
        val (repository, dataSource, _) = repository()

        repository.syncCurrentToken()
        repository.syncCurrentToken()

        coVerify(exactly = 1) { dataSource.registerDevice(any(), any(), any()) }
    }

    @Test
    fun `should unregister best effort and always succeed`() = runTest {
        val (repository, dataSource, _) = repository(
            registerResult = Result.failure(IllegalStateException("offline"))
        )

        repository.syncCurrentToken()
        val result = repository.unregisterCurrentDevice()

        assertTrue(result.isSuccess)
        coVerify(exactly = 1) { dataSource.unregisterDevice("installation-id") }
    }

    @Test
    fun `should validate tokens and app versions`() {
        assertTrue(isValidFcmToken(validToken))
        assertTrue(!isValidFcmToken("short"))
        assertTrue(!isValidFcmToken("f".repeat(31) + " "))
        assertTrue(sanitizeAppVersion("  1.0  ") == "1.0")
        assertTrue(sanitizeAppVersion("x".repeat(51)) == null)
    }
}