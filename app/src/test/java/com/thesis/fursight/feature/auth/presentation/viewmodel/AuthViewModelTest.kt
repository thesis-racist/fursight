package com.thesis.fursight.feature.auth.presentation.viewmodel

import android.app.Activity
import com.thesis.fursight.feature.auth.domain.model.AuthFailure
import com.thesis.fursight.feature.auth.domain.model.GoogleSignInProfile
import com.thesis.fursight.feature.auth.domain.repository.AuthRepository
import com.thesis.fursight.feature.auth.presentation.state.EmailAuthStep
import com.thesis.fursight.test.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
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
    fun `google sign in remembers session by default`() = runTest {
        val repository = repository()
        val activity = mockk<Activity>()
        coEvery { repository.signInWithGoogle(activity) } returns
            Result.success(GoogleSignInProfile(displayName = null, avatarUrl = null))
        var completed = false
        val viewModel = AuthViewModel(repository)
        advanceUntilIdle()

        viewModel.signInWithGoogle(activity = activity, onSuccess = { _, _ -> completed = true })
        advanceUntilIdle()

        assertTrue(completed)
        assertTrue(viewModel.isLoggedIn.value)
        coVerify(exactly = 1) { repository.setSessionPersistence(true) }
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
            viewModel.authNotice.value
        )
        assertNull(viewModel.authError.value)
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
                viewModel.authNotice.value
            )
            assertNull(viewModel.authError.value)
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
        runCurrent()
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
            val activity = mockk<Activity>()
            coEvery { repository.signInWithGoogle(activity) } returns
                Result.failure(IllegalStateException("Identity already exists"))
            val viewModel = AuthViewModel(repository)
            advanceUntilIdle()

            viewModel.signInWithGoogle(activity = activity, onSuccess = { _, _ -> })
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
    fun `sign in shows connection message when offline`() =
        runTest {
            val repository = repository()
            coEvery { repository.signIn(any(), any()) } returns
                Result.failure(AuthFailure.NetworkUnavailable())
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
            assertEquals(
                "No internet connection. Check your connection and try again.",
                viewModel.authError.value
            )
            coVerify(exactly = 1) {
                repository.signIn(any(), any())
            }
        }

    @Test
    fun `sign in delegates email format validation to the server`() =
        runTest {
            val repository = repository()
            coEvery { repository.signIn(any(), any()) } returns
                Result.failure(AuthFailure.InvalidCredentials())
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
            assertEquals(
                "Incorrect email or password. New here? Create an account.",
                viewModel.authError.value
            )
            coVerify(exactly = 1) {
                repository.signIn(any(), any())
            }
        }

    @Test
    fun `sign up delegates email format validation to the server`() =
        runTest {
            val repository = repository()
            coEvery { repository.signUp(any(), any()) } returns
                Result.failure(AuthFailure.InvalidCredentials())
            var otpSent = false
            val viewModel = AuthViewModel(repository)
            advanceUntilIdle()

            viewModel.signUp(
                email = "not-an-email",
                password = "StrongPass9!",
                onOtpSent = { otpSent = true }
            )
            advanceUntilIdle()

            assertFalse(otpSent)
            assertEquals(EmailAuthStep.None, viewModel.emailAuthStep.value)
            assertEquals(
                "Couldn't create the account. Please try again or sign in.",
                viewModel.authError.value
            )
            coVerify(exactly = 1) {
                repository.signUp(any(), any())
            }
        }

    @Test
    fun `password reset surfaces only network failures`() =
        runTest {
            val repository = repository()
            coEvery { repository.sendPasswordResetEmail(any()) } returns
                Result.failure(AuthFailure.NetworkUnavailable())
            var completed = false
            val viewModel = AuthViewModel(repository)
            advanceUntilIdle()

            viewModel.sendPasswordResetEmail("not-an-email") {
                completed = true
            }
            advanceUntilIdle()

            assertFalse(completed)
            assertNull(viewModel.pendingPasswordResetEmail.value)
            assertEquals(
                "No internet connection. Check your connection and try again.",
                viewModel.authError.value
            )
            coVerify(exactly = 1) {
                repository.sendPasswordResetEmail(any())
            }
        }

    @Test
    fun `password reset stays non revealing when server rejects the email`() =
        runTest {
            val repository = repository()
            coEvery { repository.sendPasswordResetEmail(any()) } returns
                Result.failure(AuthFailure.InvalidCredentials())
            var completed = false
            val viewModel = AuthViewModel(repository)
            advanceUntilIdle()

            viewModel.sendPasswordResetEmail("not-an-email") {
                completed = true
            }
            advanceUntilIdle()

            assertTrue(completed)
            assertEquals(
                "If an account exists for this email, password reset instructions have been sent.",
                viewModel.authNotice.value
            )
            assertNull(viewModel.authError.value)
        }

    @Test
    fun `sign up shows connection message when offline`() = runTest {
        val repository = repository()
        coEvery { repository.signUp(any(), any()) } returns
            Result.failure(AuthFailure.NetworkUnavailable())
        var otpSent = false
        val viewModel = AuthViewModel(repository)
        advanceUntilIdle()

        viewModel.signUp(
            email = "user@example.com",
            password = "StrongPass9!",
            onOtpSent = { otpSent = true }
        )
        advanceUntilIdle()

        assertFalse(otpSent)
        assertEquals(
            "No internet connection. Check your connection and try again.",
            viewModel.authError.value
        )
    }

    @Test
    fun `google sign in shows connection message when offline`() = runTest {
        val repository = repository()
        val activity = mockk<Activity>()
        coEvery { repository.signInWithGoogle(activity) } returns
            Result.failure(AuthFailure.NetworkUnavailable())
        var completed = false
        val viewModel = AuthViewModel(repository)
        advanceUntilIdle()

        viewModel.signInWithGoogle(activity = activity, onSuccess = { _, _ -> completed = true })
        advanceUntilIdle()

        assertFalse(completed)
        assertEquals(
            "No internet connection. Check your connection and try again.",
            viewModel.authError.value
        )
    }

    @Test
    fun `dismissed google picker shows no error`() =
        runTest {
            val repository = repository()
            val activity = mockk<Activity>()
            coEvery { repository.signInWithGoogle(activity) } returns
                Result.failure(AuthFailure.Cancelled())
            var completed = false
            val viewModel = AuthViewModel(repository)
            advanceUntilIdle()

            viewModel.signInWithGoogle(activity = activity, onSuccess = { _, _ -> completed = true })
            advanceUntilIdle()

            assertFalse(completed)
            assertNull(viewModel.authError.value)
            assertFalse(viewModel.isLoading.value)
        }

    @Test
    fun `google sign in keeps fallback message for non network failures`() =
        runTest {
            val repository = repository()
            val activity = mockk<Activity>()
            coEvery { repository.signInWithGoogle(activity) } returns
                Result.failure(AuthFailure.InvalidCredentials())
            var completed = false
            val viewModel = AuthViewModel(repository)
            advanceUntilIdle()

            viewModel.signInWithGoogle(activity = activity, onSuccess = { _, _ -> completed = true })
            advanceUntilIdle()

            assertFalse(completed)
            assertEquals(
                "Unable to continue with Google. Sign in another way or try again.",
                viewModel.authError.value
            )
        }

    @Test
    fun `sign up prompts signing in when email is already registered`() =
        runTest {
            val repository = repository()
            coEvery { repository.signUp(any(), any()) } returns
                Result.failure(AuthFailure.EmailAlreadyRegistered())
            var otpSent = false
            val viewModel = AuthViewModel(repository)
            advanceUntilIdle()

            viewModel.signUp(
                email = "user@example.com",
                password = "StrongPass9!",
                onOtpSent = { otpSent = true }
            )
            advanceUntilIdle()

            assertFalse(otpSent)
            assertEquals(EmailAuthStep.None, viewModel.emailAuthStep.value)
            assertEquals(
                "An account already exists with this email. Try signing in instead.",
                viewModel.authError.value
            )
        }

    @Test
    fun `sign up shows eight character message when server rejects weak password`() =
        runTest {
            val repository = repository()
            coEvery { repository.signUp(any(), any()) } returns
                Result.failure(AuthFailure.WeakPassword())
            var otpSent = false
            val viewModel = AuthViewModel(repository)
            advanceUntilIdle()

            viewModel.signUp(
                email = "user@example.com",
                password = "short",
                onOtpSent = { otpSent = true }
            )
            advanceUntilIdle()

            assertFalse(otpSent)
            assertEquals(
                "Password must be at least 8 characters.",
                viewModel.authError.value
            )
        }

    @Test
    fun `change password shows eight character message when server rejects`() =
        runTest {
            val repository = repository()
            coEvery { repository.updatePasswordWithMetadata(any()) } returns
                Result.failure(AuthFailure.WeakPassword())
            var success: Boolean? = null
            var message: String? = null
            val viewModel = AuthViewModel(repository)
            advanceUntilIdle()

            viewModel.addPasswordToGoogleAccount(
                newPassword = "short",
                onComplete = { result, error ->
                    success = result
                    message = error
                }
            )
            advanceUntilIdle()

            assertEquals(false, success)
            assertEquals("Password must be at least 8 characters.", message)
        }

    @Test
    fun `password reset confirmation uses the notice channel not the error`() =
        runTest {
            val repository = repository()
            coEvery { repository.sendPasswordResetEmail(any()) } returns
                Result.success(Unit)
            val viewModel = AuthViewModel(repository)
            advanceUntilIdle()

            viewModel.sendPasswordResetEmail("user@example.com") {}
            runCurrent()

            assertEquals(
                "If an account exists for this email, " +
                    "password reset instructions have been sent.",
                viewModel.authNotice.value
            )
            assertNull(viewModel.authError.value)
        }

    @Test
    fun `password reset network failure stays in the error channel`() = runTest {
        val repository = repository()
        coEvery { repository.sendPasswordResetEmail(any()) } returns
            Result.failure(AuthFailure.NetworkUnavailable())
        var completed = false
        val viewModel = AuthViewModel(repository)
        advanceUntilIdle()

        viewModel.sendPasswordResetEmail("user@example.com") {
            completed = true
        }
        advanceUntilIdle()

        assertFalse(completed)
        assertEquals(
            "No internet connection. Check your connection and try again.",
            viewModel.authError.value
        )
        assertNull(viewModel.authNotice.value)
    }

    @Test
    fun `starting a new auth operation clears both channels`() = runTest {
        val repository = repository()
        coEvery { repository.sendPasswordResetEmail(any()) } returns
            Result.success(Unit)
        val viewModel = AuthViewModel(repository)
        advanceUntilIdle()
        viewModel.sendPasswordResetEmail("user@example.com") {}
        runCurrent()
        assertNotNull(viewModel.authNotice.value)

        coEvery { repository.signIn(any(), any()) } returns
            Result.failure(AuthFailure.InvalidCredentials())
        viewModel.signIn(
            email = "user@example.com",
            password = "secret",
            onSuccess = {}
        )
        advanceUntilIdle()

        assertNull(viewModel.authNotice.value)
        assertNotNull(viewModel.authError.value)
    }

    @Test
    fun `clearError clears both the error and notice channels`() = runTest {
        val repository = repository()
        coEvery { repository.sendPasswordResetEmail(any()) } returns
            Result.success(Unit)
        val viewModel = AuthViewModel(repository)
        advanceUntilIdle()
        viewModel.sendPasswordResetEmail("user@example.com") {}
        runCurrent()

        viewModel.clearError()

        assertNull(viewModel.authNotice.value)
        assertNull(viewModel.authError.value)
    }

    @Test
    fun `reset otp without a pending reset reports a controlled error`() = runTest {
        val repository = repository()
        val viewModel = AuthViewModel(repository)
        advanceUntilIdle()

        viewModel.verifyPasswordResetOtp("123456") {}
        advanceUntilIdle()

        assertEquals(
            "No pending password reset found. Please start over.",
            viewModel.authError.value
        )
    }

    @Test
    fun `cancelling a password reset clears both channels`() = runTest {
        val repository = repository()
        coEvery { repository.sendPasswordResetEmail(any()) } returns
            Result.success(Unit)
        val viewModel = AuthViewModel(repository)
        advanceUntilIdle()
        viewModel.sendPasswordResetEmail("user@example.com") {}
        runCurrent()

        viewModel.cancelPasswordReset()

        assertNull(viewModel.authNotice.value)
        assertNull(viewModel.authError.value)
        assertNull(viewModel.pendingPasswordResetEmail.value)
    }

    @Test
    fun `password reset send starts the resend cooldown`() = runTest {
        val repository = repository()
        coEvery { repository.sendPasswordResetEmail(any()) } returns
            Result.success(Unit)
        val viewModel = AuthViewModel(repository)
        advanceUntilIdle()

        viewModel.sendPasswordResetEmail("user@example.com") {}
        runCurrent()

        assertEquals(60, viewModel.resendSecondsRemaining.value)
    }

    @Test
    fun `password reset send is blocked while the cooldown is running`() = runTest {
        val repository = repository()
        coEvery { repository.sendPasswordResetEmail(any()) } returns
            Result.success(Unit)
        val viewModel = AuthViewModel(repository)
        advanceUntilIdle()

        viewModel.sendPasswordResetEmail("user@example.com") {}
        runCurrent()
        var secondCallCompleted = false
        viewModel.sendPasswordResetEmail("user@example.com") {
            secondCallCompleted = true
        }
        advanceUntilIdle()

        assertFalse(secondCallCompleted)
        coVerify(exactly = 1) { repository.sendPasswordResetEmail(any()) }
    }

    @Test
    fun `resend cooldown counts down to zero`() = runTest {
        val repository = repository()
        coEvery { repository.sendPasswordResetEmail(any()) } returns
            Result.success(Unit)
        val viewModel = AuthViewModel(repository)
        advanceUntilIdle()
        viewModel.sendPasswordResetEmail("user@example.com") {}
        runCurrent()

        advanceTimeBy(59_000L)
        runCurrent()
        assertEquals(1, viewModel.resendSecondsRemaining.value)

        advanceTimeBy(1_000L)
        runCurrent()
        assertEquals(0, viewModel.resendSecondsRemaining.value)
    }

    @Test
    fun `password reset send proceeds again once the cooldown expires`() = runTest {
        val repository = repository()
        coEvery { repository.sendPasswordResetEmail(any()) } returns
            Result.success(Unit)
        val viewModel = AuthViewModel(repository)
        advanceUntilIdle()
        viewModel.sendPasswordResetEmail("user@example.com") {}
        runCurrent()

        advanceTimeBy(60_000L)
        runCurrent()
        var secondCallCompleted = false
        viewModel.sendPasswordResetEmail("user@example.com") {
            secondCallCompleted = true
        }
        advanceUntilIdle()

        assertTrue(secondCallCompleted)
        coVerify(exactly = 2) { repository.sendPasswordResetEmail(any()) }
    }

    @Test
    fun `cancelling a password reset clears the resend cooldown`() = runTest {
        val repository = repository()
        coEvery { repository.sendPasswordResetEmail(any()) } returns
            Result.success(Unit)
        val viewModel = AuthViewModel(repository)
        advanceUntilIdle()
        viewModel.sendPasswordResetEmail("user@example.com") {}
        runCurrent()

        viewModel.cancelPasswordReset()
        advanceUntilIdle()

        assertEquals(0, viewModel.resendSecondsRemaining.value)
    }

    @Test
    fun `sign up starts the resend cooldown`() = runTest {
        val repository = repository()
        coEvery { repository.signUp(any(), any()) } returns Result.success(Unit)
        val viewModel = AuthViewModel(repository)
        advanceUntilIdle()

        viewModel.signUp("user@example.com", "StrongPass9!") {}
        runCurrent()

        assertEquals(60, viewModel.resendSecondsRemaining.value)
    }

    @Test
    fun `registration resend is blocked while the cooldown is running`() = runTest {
        val repository = repository()
        coEvery { repository.signUp(any(), any()) } returns Result.success(Unit)
        coEvery { repository.resendConfirmationEmail(any()) } returns
            Result.success(Unit)
        val viewModel = AuthViewModel(repository)
        advanceUntilIdle()
        viewModel.signUp("user@example.com", "StrongPass9!") {}
        runCurrent()

        viewModel.resendRegistrationOtp()
        advanceUntilIdle()

        coVerify(exactly = 0) { repository.resendConfirmationEmail(any()) }
    }

    @Test
    fun `registration resend proceeds once the cooldown expires`() = runTest {
        val repository = repository()
        coEvery { repository.signUp(any(), any()) } returns Result.success(Unit)
        coEvery { repository.resendConfirmationEmail(any()) } returns
            Result.success(Unit)
        val viewModel = AuthViewModel(repository)
        advanceUntilIdle()
        viewModel.signUp("user@example.com", "StrongPass9!") {}
        runCurrent()

        advanceTimeBy(60_000L)
        runCurrent()
        viewModel.resendRegistrationOtp()
        runCurrent()

        coVerify(exactly = 1) { repository.resendConfirmationEmail(any()) }
        assertTrue(viewModel.resendSecondsRemaining.value > 0)
    }

    @Test
    fun `back to login from otp clears the resend cooldown`() = runTest {
        val repository = repository()
        coEvery { repository.signUp(any(), any()) } returns Result.success(Unit)
        val viewModel = AuthViewModel(repository)
        advanceUntilIdle()
        viewModel.signUp("user@example.com", "StrongPass9!") {}
        runCurrent()

        viewModel.resetEmailAuth()
        advanceUntilIdle()

        assertEquals(0, viewModel.resendSecondsRemaining.value)
    }

    @Test
    fun `cooldown starts at the same value for a first and a duplicate signup`() =
        runTest {
            val fresh = repository()
            coEvery { fresh.signUp(any(), any()) } returns Result.success(Unit)
            val freshViewModel = AuthViewModel(fresh)
            advanceUntilIdle()
            freshViewModel.signUp("user@example.com", "StrongPass9!") {}
            runCurrent()
            val freshRemaining = freshViewModel.resendSecondsRemaining.value

            val duplicate = repository()
            coEvery { duplicate.signUp(any(), any()) } returns Result.success(Unit)
            val duplicateViewModel = AuthViewModel(duplicate)
            advanceUntilIdle()
            duplicateViewModel.signUp("user@example.com", "StrongPass9!") {}
            runCurrent()
            val duplicateRemaining = duplicateViewModel.resendSecondsRemaining.value

            assertEquals(60, freshRemaining)
            assertEquals(60, duplicateRemaining)
        }

    @Test
    fun `otp verification does not persist a session by default`() = runTest {
        val repository = repository()
        coEvery { repository.signUp(any(), any()) } returns Result.success(Unit)
        coEvery { repository.verifyOtp(any(), any()) } returns Result.success(Unit)
        val viewModel = AuthViewModel(repository)
        advanceUntilIdle()
        viewModel.signUp(
            email = "user@example.com",
            password = "StrongPass9!",
            rememberMe = false,
            onOtpSent = {}
        )
        advanceUntilIdle()

        viewModel.verifyRegistrationOtp("123456") {}
        advanceUntilIdle()

        coVerify(exactly = 1) { repository.setSessionPersistence(false) }
    }

    @Test
    fun `otp verification persists a session when the user opted in`() = runTest {
        val repository = repository()
        coEvery { repository.signUp(any(), any()) } returns Result.success(Unit)
        coEvery { repository.verifyOtp(any(), any()) } returns Result.success(Unit)
        val viewModel = AuthViewModel(repository)
        advanceUntilIdle()
        viewModel.signUp(
            email = "user@example.com",
            password = "StrongPass9!",
            rememberMe = true,
            onOtpSent = {}
        )
        advanceUntilIdle()

        viewModel.verifyRegistrationOtp("123456") {}
        advanceUntilIdle()

        coVerify(exactly = 1) { repository.setSessionPersistence(true) }
    }

    @Test
    fun `google account linking never persists a session`() = runTest {
        val repository = repository()
        coEvery { repository.signIn(any(), any()) } returns Result.success(Unit)
        coEvery { repository.linkGoogleIdentity() } returns Result.success(Unit)
        val viewModel = AuthViewModel(repository)
        advanceUntilIdle()

        viewModel.verifyPasswordAndLinkGoogle("user@example.com", "secret") { _, _ -> }
        advanceUntilIdle()

        coVerify(exactly = 1) { repository.setSessionPersistence(false) }
    }

    @Test
    fun `resetting email auth clears the pending remember choice`() = runTest {
        val repository = repository()
        coEvery { repository.signUp(any(), any()) } returns Result.success(Unit)
        coEvery { repository.verifyOtp(any(), any()) } returns Result.success(Unit)
        val viewModel = AuthViewModel(repository)
        advanceUntilIdle()
        viewModel.signUp(
            email = "user@example.com",
            password = "StrongPass9!",
            rememberMe = true,
            onOtpSent = {}
        )
        advanceUntilIdle()

        viewModel.resetEmailAuth()
        advanceUntilIdle()
        viewModel.verifyRegistrationOtp("123456") {}
        advanceUntilIdle()

        coVerify(exactly = 0) { repository.setSessionPersistence(true) }
    }

    @Test
    fun `registration otp without a pending signup reports a controlled error`() =
        runTest {
            val repository = repository()
            var completed = false
            val viewModel = AuthViewModel(repository)
            advanceUntilIdle()

            viewModel.verifyRegistrationOtp("123456") { completed = true }
            advanceUntilIdle()

            assertFalse(completed)
            assertEquals(
                "This verification has expired. Please register again or sign in.",
                viewModel.authError.value
            )
            coVerify(exactly = 0) { repository.verifyOtp(any(), any()) }
        }
}
