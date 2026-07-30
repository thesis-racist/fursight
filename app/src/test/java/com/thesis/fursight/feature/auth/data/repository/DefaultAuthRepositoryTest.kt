package com.thesis.fursight.feature.auth.data.repository

import com.thesis.fursight.feature.auth.data.local.SessionStore
import com.thesis.fursight.feature.auth.data.remote.GoogleSignInManager
import com.thesis.fursight.feature.auth.data.remote.SupabaseAuthDataSource
import io.github.jan.supabase.auth.user.UserSession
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

