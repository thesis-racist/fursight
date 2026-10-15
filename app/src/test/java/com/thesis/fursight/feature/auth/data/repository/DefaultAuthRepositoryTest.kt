package com.thesis.fursight.feature.auth.data.repository

import android.app.Activity
import com.thesis.fursight.feature.auth.data.local.SessionStore
import com.thesis.fursight.feature.auth.data.remote.GoogleSignInManager
import com.thesis.fursight.feature.auth.data.remote.SupabaseAuthDataSource
import com.thesis.fursight.feature.auth.domain.model.AuthFailure
import com.thesis.fursight.feature.auth.domain.model.GoogleSignInProfile
import io.github.jan.supabase.auth.user.UserSession
import io.github.jan.supabase.exceptions.HttpRequestException
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.http.HttpMethod
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DefaultAuthRepositoryTest {
    private val authDataSource = mockk<SupabaseAuthDataSource>()
    private val sessionStore = mockk<SessionStore>()
    private val googleSignInManager = mockk<GoogleSignInManager>()
    private val repository = DefaultAuthRepository(
        authDataSource,
        sessionStore,
        googleSignInManager
    )

    @Test
    fun `logout always clears local state when remote revoke fails`() =
        runTest {
            coEvery { authDataSource.signOut() } throws
                IllegalStateException("offline")
            coEvery { authDataSource.clearLocalSession() } returns Unit
            coEvery { sessionStore.deleteSession() } returns Unit
            coEvery { googleSignInManager.signOut() } returns
                Result.success(Unit)

            val result = repository.signOut()

            assertTrue(result.isSuccess)
            coVerify(exactly = 1) { authDataSource.clearLocalSession() }
            coVerify(exactly = 1) { sessionStore.deleteSession() }
            coVerify(exactly = 1) { googleSignInManager.signOut() }
        }

    @Test
    fun `logout reports local cleanup failure after attempting all cleanup`() =
        runTest {
            coEvery { authDataSource.signOut() } returns Unit
            coEvery { authDataSource.clearLocalSession() } throws
                IllegalStateException("local clear failed")
            coEvery { sessionStore.deleteSession() } returns Unit
            coEvery { googleSignInManager.signOut() } returns
                Result.success(Unit)

            val result = repository.signOut()

            assertTrue(result.isFailure)
            coVerify(exactly = 1) { sessionStore.deleteSession() }
            coVerify(exactly = 1) { googleSignInManager.signOut() }
        }

    @Test
    fun `restore does not query auth when no persisted session exists`() =
        runTest {
            every { sessionStore.hasPersistedSession() } returns false

            val restored = repository.restoreSavedSession()

            assertFalse(restored)
            coVerify(exactly = 0) { sessionStore.loadSession() }
            coVerify(exactly = 0) { authDataSource.restoreSession(any()) }
        }

    @Test
    fun `restore imports persisted session`() = runTest {
        val session = mockk<UserSession>()
        every { sessionStore.hasPersistedSession() } returns true
        coEvery { sessionStore.loadSession() } returns session
        coEvery { authDataSource.restoreSession(session) } returns Unit

        val restored = repository.restoreSavedSession()

        assertTrue(restored)
        coVerify(exactly = 1) { authDataSource.restoreSession(session) }
    }

    @Test
    fun `remember preference is applied to current session`() = runTest {
        val session = mockk<UserSession>()
        every { authDataSource.getCurrentSession() } returns session
        coEvery { sessionStore.setPersistence(true, session) } returns Unit

        val result = repository.setSessionPersistence(true)

        assertTrue(result.isSuccess)
        coVerify(exactly = 1) {
            sessionStore.setPersistence(true, session)
        }
    }

    private fun httpRequestException() = HttpRequestException(
            "HTTP request to https://example.supabase.co/auth/v1/token " +
                "(POST) failed with message: Unable to resolve host",
            HttpRequestBuilder().apply {
                method = HttpMethod.Post
            }
        )

    @Test
    fun `sign in reports no connection for supabase http request failure`() = runTest {
        // This is the exact wrapper supabase-kt 3.0.2 throws when DNS resolution
        // fails. It extends Exception (not IOException) and has no nested cause,
        // so an IOException-only check silently misses it.
        coEvery { authDataSource.signInWithEmail(any(), any()) } throws
            httpRequestException()

        val result = repository.signIn("user@example.com", "StrongPass9!")

        assertTrue(result.exceptionOrNull() is AuthFailure.NetworkUnavailable)
    }

    @Test
    fun `sign up reports no connection for supabase http request failure`() = runTest {
        coEvery { authDataSource.signUpWithEmail(any(), any()) } throws
            httpRequestException()

        val result = repository.signUp("user@example.com", "StrongPass9!")

        assertTrue(result.exceptionOrNull() is AuthFailure.NetworkUnavailable)
    }

    @Test
    fun `sign in reports no connection when host lookup fails`() = runTest {
        coEvery { authDataSource.signInWithEmail(any(), any()) } throws
            java.net.UnknownHostException("api.supabase.co")

        val result = repository.signIn("user@example.com", "StrongPass9!")

        assertTrue(result.exceptionOrNull() is AuthFailure.NetworkUnavailable)
    }

    @Test
    fun `sign in reports no connection when socket connect fails`() = runTest {
        coEvery { authDataSource.signInWithEmail(any(), any()) } throws
            java.net.ConnectException("Failed to connect to /10.0.2.16")

        val result = repository.signIn("user@example.com", "StrongPass9!")

        assertTrue(result.exceptionOrNull() is AuthFailure.NetworkUnavailable)
    }

    @Test
    fun `sign in reports no connection when transport failure is nested`() = runTest {
        val wrapped = IllegalStateException(
            "supabase-kt request failed",
            java.net.SocketTimeoutException("timeout")
        )
        coEvery { authDataSource.signInWithEmail(any(), any()) } throws wrapped

        val result = repository.signIn("user@example.com", "StrongPass9!")

        assertTrue(result.exceptionOrNull() is AuthFailure.NetworkUnavailable)
    }

    @Test
    fun `sign up reports no connection when transport fails`() = runTest {
        coEvery { authDataSource.signUpWithEmail(any(), any()) } throws
            java.net.UnknownHostException("api.supabase.co")

        val result = repository.signUp("user@example.com", "StrongPass9!")

        assertTrue(result.exceptionOrNull() is AuthFailure.NetworkUnavailable)
    }

    @Test
    fun `google sign in reports no connection when transport fails`() = runTest {
        val activity = mockk<Activity>()
        coEvery { googleSignInManager.signIn(activity) } returns Result.failure(
            java.net.UnknownHostException("accounts.google.com")
        )

        val result = repository.signInWithGoogle(activity)

        assertTrue(result.exceptionOrNull() is AuthFailure.NetworkUnavailable)
    }

    @Test
    fun `google sign in keeps non network failures unmapped`() = runTest {
        val activity = mockk<Activity>()
        coEvery { googleSignInManager.signIn(activity) } returns Result.failure(
            IllegalStateException("Received invalid credential type")
        )

        val result = repository.signInWithGoogle(activity)

        assertTrue(result.isFailure)
        assertFalse(result.exceptionOrNull() is AuthFailure)
    }

    @Test
    fun `sign in keeps unmapped failures as the original exception`() = runTest {
        coEvery { authDataSource.signInWithEmail(any(), any()) } throws
            IllegalStateException("unexpected")

        val result = repository.signIn("user@example.com", "StrongPass9!")

        assertTrue(result.exceptionOrNull() is IllegalStateException)
    }

    @Test
    fun `password recovery update signs out locally`() = runTest {
        coEvery { authDataSource.updatePassword("StrongPass9!") } returns mockk()
        coEvery { authDataSource.signOut() } returns Unit
        coEvery { authDataSource.clearLocalSession() } returns Unit
        coEvery { sessionStore.deleteSession() } returns Unit
        coEvery { googleSignInManager.signOut() } returns
            Result.success(Unit)

        val result = repository.updatePasswordAfterReset("StrongPass9!")

        assertTrue(result.isSuccess)
        coVerify(exactly = 1) { authDataSource.updatePassword("StrongPass9!") }
        coVerify(exactly = 1) { authDataSource.clearLocalSession() }
        coVerify(exactly = 1) { sessionStore.deleteSession() }
    }
}

