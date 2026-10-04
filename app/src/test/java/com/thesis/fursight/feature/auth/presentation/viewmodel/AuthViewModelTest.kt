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

    private fun repository(
        restored: Boolean = false
    ): AuthRepository = mockk(relaxed = true) {
        coEvery { restoreSavedSession() } returns restored
        coEvery { setSessionPersistence(any()) } returns Result.success(Unit)
        coEvery { signOut() } returns Result.success(Unit)
        every { getHasPasswordFromMetadata() } returns false
        every { hasPassword() } returns false
    }

    @Test
    fun `should mark session check complete when no session is restored`() =
        runTest {
            val viewModel = AuthViewModel(repository(restored = false))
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
    fun `should apply remember preference after email sign in`() = runTest {
        val repository = repository()
        coEvery {
            repository.signIn("user@example.com", "secret")
        } returns Result.success(Unit)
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
        coVerify(exactly = 1) {
            repository.setSessionPersistence(true)
        }
    }

    @Test
    fun `should clean up sign in when secure persistence fails`() = runTest {
        val repository = repository()
        coEvery { repository.signIn(any(), any()) } returns
            Result.success(Unit)
        coEvery { repository.setSessionPersistence(true) } returns
            Result.failure(IllegalStateException("keystore unavailable"))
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

        assertFalse(completed)
        assertFalse(viewModel.isLoggedIn.value)
        assertEquals(
            "Unable to complete sign in securely. Please try again.",
            viewModel.authError.value
        )
        coVerify(exactly = 1) { repository.signOut() }
    }

    @Test
    fun `should update password without client policy gate`() = runTest {
        val repository = repository()
        coEvery {
            repository.updatePasswordWithMetadata(any())
        } returns Result.success(Unit)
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

        assertEquals(true, success)
        assertNull(message)
        coVerify(exactly = 1) {
            repository.updatePasswordWithMetadata("weak")
        }
    }

    @Test
    fun `should sign up without client password policy gate`() = runTest {
        val repository = repository()
        coEvery {
            repository.signUp(any(), any())
        } returns Result.success(Unit)
        var otpSent = false
        val viewModel = AuthViewModel(repository)
        advanceUntilIdle()

        viewModel.signUp(
            email = "user@example.com",
            password = "weak",
            onOtpSent = { otpSent = true }
        )
        advanceUntilIdle()

        assertTrue(otpSent)
        assertNull(viewModel.authError.value)
        coVerify(exactly = 1) {
            repository.signUp("user@example.com", "weak")
        }
    }

    @Test
    fun `should clear login state after local logout cleanup`() =
        runTest {
            val repository = repository(restored = true)
            val viewModel = AuthViewModel(repository)
            advanceUntilIdle()

            var completed = false
            viewModel.logout { completed = true }
            advanceUntilIdle()

            assertTrue(completed)
            assertFalse(viewModel.isLoggedIn.value)
            assertFalse(viewModel.hasPassword.value)
            assertEquals(EmailAuthStep.None, viewModel.emailAuthStep.value)
            assertNull(viewModel.authError.value)
            coVerify(exactly = 1) { repository.signOut() }
        }

    @Test
    fun `password reset success shows generic public message`() = runTest {
        val repository = repository()
        coEvery {
            repository.sendPasswordResetEmail("user@example.com")
        } returns Result.success(Unit)
        var completed = false
        val viewModel = AuthViewModel(repository)
        advanceUntilIdle()

        viewModel.sendPasswordResetEmail(" user@example.com ") {
            completed = true
        }
        advanceUntilIdle()

        assertTrue(completed)
        assertEquals(
            "user@example.com",
            viewModel.pendingPasswordResetEmail.value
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
                repository.sendPasswordResetEmail("missing@example.com")
            } returns Result.failure(IllegalStateException("User not found"))
            var completed = false
            val viewModel = AuthViewModel(repository)
            advanceUntilIdle()

            viewModel.sendPasswordResetEmail("missing@example.com") {
                completed = true
            }
            advanceUntilIdle()

            assertTrue(completed)
            assertEquals(
                "If an account exists for this email, " +
                    "password reset instructions have been sent.",
                viewModel.authError.value
            )
            assertFalse(
                viewModel.authError.value.orEmpty().contains(
                    "user not found",
                    ignoreCase = true
                )
            )
        }

    @Test
    fun `password recovery completion leaves login state cleared`() = runTest {
        val repository = repository(restored = true)
        coEvery { repository.updatePasswordAfterReset(any()) } returns
            Result.success(Unit)
        val viewModel = AuthViewModel(repository)
        advanceUntilIdle()
        viewModel.sendPasswordResetEmail("user@example.com") {}
        advanceUntilIdle()
        var completed = false

        viewModel.updatePasswordAfterReset("StrongPass9!") {
            completed = true
        }
        advanceUntilIdle()

        assertTrue(completed)
        assertFalse(viewModel.isLoggedIn.value)
        assertFalse(viewModel.hasPassword.value)
        assertNull(viewModel.pendingPasswordResetEmail.value)
    }

    @Test
    fun `google identity conflict does not disclose account existence`() =
        runTest {
            val repository = repository()
            coEvery { repository.signInWithGoogle() } returns
                Result.failure(IllegalStateException("Identity already exists"))
            val viewModel = AuthViewModel(repository)
            advanceUntilIdle()

            viewModel.signInWithGoogle(onSuccess = { _, _ -> })
            advanceUntilIdle()

            assertEquals(
                "Unable to continue with Google. " +
                    "Sign in another way or try again.",
                viewModel.authError.value
            )
            assertFalse(
                viewModel.authError.value.orEmpty().contains(
                    "already exists",
                    ignoreCase = true
                )
            )
        }

    @Test
    fun `should not call repository when sign in email is invalid`() =
        runTest {
            val repository = repository()
            var completed = false
            val viewModel = AuthViewModel(repository)
            advanceUntilIdle()

            viewModel.signIn(
                email = "not-an-email",
                password = "secret",
                rememberMe = true,
                onSuccess = { completed = true }
            )
            advanceUntilIdle()

            assertFalse(completed)
            assertFalse(viewModel.isLoggedIn.value)
            assertFalse(viewModel.isLoading.value)
            assertNull(viewModel.authError.value)
            coVerify(exactly = 0) {
                repository.signIn(any(), any())
            }
        }

    @Test
    fun `should not call repository when sign up email is invalid`() =
        runTest {
            val repository = repository()
            val viewModel = AuthViewModel(repository)
            advanceUntilIdle()

            viewModel.signUp(
                email = "not-an-email",
                password = "StrongPass9!",
                onOtpSent = {}
            )
            advanceUntilIdle()

            assertEquals(EmailAuthStep.None, viewModel.emailAuthStep.value)
            assertNull(viewModel.authError.value)
            coVerify(exactly = 0) {
                repository.signUp(any(), any())
            }
        }

    @Test
    fun `password reset email invalid does not call repository`() =
        runTest {
            val repository = repository()
            var completed = false
            val viewModel = AuthViewModel(repository)
            advanceUntilIdle()

            viewModel.sendPasswordResetEmail("not-an-email") {
                completed = true
            }
            advanceUntilIdle()

            assertFalse(completed)
            assertNull(viewModel.pendingPasswordResetEmail.value)
            assertNull(viewModel.authError.value)
            coVerify(exactly = 0) {
                repository.sendPasswordResetEmail(any())
            }
        }
}
