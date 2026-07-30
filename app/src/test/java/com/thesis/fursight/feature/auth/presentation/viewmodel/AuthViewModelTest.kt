package com.thesis.fursight.feature.auth.presentation.viewmodel

import com.thesis.fursight.core.security.PasswordPolicy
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
        coEvery {
            repository.signIn("user@example.com", "secret")
        } returns Result.success(Unit)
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
    fun `should reject password outside hosted policy`() = runTest {
        val repository = repository()
        var success: Boolean? = null
        var message: String? = null
        val viewModel = AuthViewModel(repository)
        advanceUntilIdle()

        viewModel.addPasswordToGoogleAccount(
            newPassword = "weak",
            onComplete = { result, error ->
                success = result
                message = error
            }
        )
        advanceUntilIdle()

        assertFalse(success ?: true)
        assertEquals(PasswordPolicy.REQUIREMENTS_MESSAGE, message)
        coVerify(exactly = 0) { repository.updatePasswordWithMetadata(any()) }
    }

    @Test
    fun `should reject signup password outside hosted policy`() = runTest {
        val repository = repository()
        val viewModel = AuthViewModel(repository)
        advanceUntilIdle()

        viewModel.signUp(
            email = "user@example.com",
            password = "weak",
            onOtpSent = {}
        )
        advanceUntilIdle()

        assertEquals(
            PasswordPolicy.REQUIREMENTS_MESSAGE,
            viewModel.authError.value
        )
        coVerify(exactly = 0) {
            repository.signUp(any(), any())
        }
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

    @Test
    fun `password reset success shows generic public message`() =
        runTest {
            val repository = repository()

            coEvery {
                repository.sendPasswordResetEmail(
                    "user@example.com"
                )
            } returns Result.success(Unit)

            var completed = false

            val viewModel =
                AuthViewModel(repository)

            advanceUntilIdle()

            viewModel.sendPasswordResetEmail(
                " user@example.com "
            ) {
                completed = true
            }

            advanceUntilIdle()

            assertTrue(completed)
            assertFalse(viewModel.isLoading.value)
            assertEquals(
                "user@example.com",
                viewModel
                    .pendingPasswordResetEmail
                    .value
            )
            assertEquals(
                "If an account exists for this email, " +
                    "password reset instructions have been sent.",
                viewModel.authError.value
            )
        }

    @Test
    fun `password reset failure shows same generic public message`() =
        runTest {
        val repository = repository()

        coEvery {
            repository.sendPasswordResetEmail(
                "missing@example.com"
            )
        } returns Result.failure(
            IllegalStateException(
                "User not found"
            )
        )

        var completed = false

        val viewModel =
            AuthViewModel(repository)

        advanceUntilIdle()

        viewModel.sendPasswordResetEmail(
            "missing@example.com"
        ) {
            completed = true
        }

        advanceUntilIdle()

        assertTrue(completed)
        assertFalse(viewModel.isLoading.value)
        assertEquals(
            "missing@example.com",
            viewModel
                .pendingPasswordResetEmail
                .value
        )
        assertEquals(
            "If an account exists for this email, " +
                "password reset instructions have been sent.",
            viewModel.authError.value
        )
        assertFalse(
            viewModel.authError.value
                .orEmpty()
                .contains(
                    "user not found",
                    ignoreCase = true
                )
        )
    }

    @Test
    fun `google identity conflict does not disclose account existence`() =
        runTest {
        val repository = repository()

        coEvery {
            repository.signInWithGoogle()
        } returns Result.failure(
            IllegalStateException(
                "Identity already exists"
            )
        )

        val viewModel =
            AuthViewModel(repository)

        advanceUntilIdle()

        viewModel.signInWithGoogle(
            onSuccess = { _, _ -> }
        )

        advanceUntilIdle()

        assertFalse(viewModel.isLoading.value)
        assertEquals(
            "Unable to continue with Google. " +
                "Sign in another way or try again.",
            viewModel.authError.value
        )
        assertFalse(
            viewModel.authError.value
                .orEmpty()
                .contains(
                    "already exists",
                    ignoreCase = true
                )
        )
    }
}