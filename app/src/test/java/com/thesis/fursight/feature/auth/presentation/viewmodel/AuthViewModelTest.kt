package com.thesis.fursight.feature.auth.presentation.viewmodel

import com.thesis.fursight.feature.auth.domain.repository.AuthRepository
import com.thesis.fursight.feature.auth.presentation.state.EmailAuthStep
import com.thesis.fursight.test.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AuthViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private fun repository(restored: Boolean = false): AuthRepository = mockk(relaxed = true) {
        coEvery { restoreSavedSession() } returns restored
        every { getHasPasswordFromMetadata() } returns false
        every { hasPassword() } returns false
    }

    @Test
    fun `should mark session check complete when no session is restored`() = runTest {
        val repository = repository(restored = false)

        val viewModel = AuthViewModel(repository)
        advanceUntilIdle()

        assertTrue(viewModel.isSessionChecked.value)
        assertFalse(viewModel.isLoggedIn.value)
    }

    @Test
    fun `should restore login and password state`() = runTest {
        val repository = repository(restored = true)
        every { repository.getHasPasswordFromMetadata() } returns true

        val viewModel = AuthViewModel(repository)
        advanceUntilIdle()

        assertTrue(viewModel.isLoggedIn.value)
        assertTrue(viewModel.hasPassword.value)
    }

    @Test
    fun `should save session after successful email sign in`() = runTest {
        val repository = repository()
        coEvery { repository.checkEmailProvider("user@example.com") } returns Result.success(
            AuthRepository.EmailProviderInfo(
                exists = true,
                providers = listOf("email"),
                isVerified = true,
                hasPassword = true
            )
        )
        coEvery {
            repository.signInWithVerificationCheck("user@example.com", "secret")
        } returns AuthRepository.SignInResult.Success
        every { repository.serializeCurrentSession() } returns "session-json"
        coEvery { repository.saveSession("session-json", true) } returns Unit
        var completed = false
        val viewModel = AuthViewModel(repository)
        advanceUntilIdle()

        viewModel.signIn(
            email = "user@example.com",
            password = "secret",
            rememberMe = true,
            onSuccess = { completed = true }
        )
        advanceUntilIdle()

        assertTrue(completed)
        assertTrue(viewModel.isLoggedIn.value)
        assertTrue(viewModel.hasPassword.value)
        assertFalse(viewModel.isLoading.value)
        coVerify(exactly = 1) { repository.saveSession("session-json", true) }
    }

    @Test
    fun `should enter verification state when email is unverified`() = runTest {
        val repository = repository()
        coEvery { repository.checkEmailProvider(any()) } returns Result.success(
            AuthRepository.EmailProviderInfo(
                exists = true,
                providers = listOf("email"),
                isVerified = false,
                hasPassword = true
            )
        )
        coEvery { repository.signInWithVerificationCheck(any(), any()) } returns
            AuthRepository.SignInResult.NeedsVerification("user@example.com")
        coEvery { repository.resendConfirmationEmail("user@example.com") } returns Result.success(Unit)
        val viewModel = AuthViewModel(repository)
        advanceUntilIdle()

        viewModel.signIn(
            email = "user@example.com",
            password = "secret",
            onSuccess = {}
        )
        advanceUntilIdle()

        assertEquals(EmailAuthStep.LoginNeedsVerification, viewModel.emailAuthStep.value)
        assertEquals("user@example.com", viewModel.pendingEmailForOtp.value)
    }

    @Test
    fun `should reject password shorter than six characters`() = runTest {
        val repository = repository()
        var success: Boolean? = null
        var message: String? = null
        val viewModel = AuthViewModel(repository)
        advanceUntilIdle()

        viewModel.addPasswordToGoogleAccount(
            newPassword = "12345",
            onComplete = { result, error ->
                success = result
                message = error
            }
        )
        advanceUntilIdle()

        assertFalse(success ?: true)
        assertEquals("Password must be at least 6 characters", message)
        coVerify(exactly = 0) { repository.updatePasswordWithMetadata(any()) }
    }

    @Test
    fun `should clear state after logout`() = runTest {
        val repository = repository(restored = true)
        coEvery { repository.signOut() } returns Result.success(Unit)
        val viewModel = AuthViewModel(repository)
        advanceUntilIdle()

        viewModel.logout()
        advanceUntilIdle()

        assertFalse(viewModel.isLoggedIn.value)
        assertEquals(EmailAuthStep.None, viewModel.emailAuthStep.value)
        assertNull(viewModel.authError.value)
    }
}
