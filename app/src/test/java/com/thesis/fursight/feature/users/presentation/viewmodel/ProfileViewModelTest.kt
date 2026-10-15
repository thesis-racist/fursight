package com.thesis.fursight.feature.users.presentation.viewmodel

import com.thesis.fursight.core.domain.CurrentUserProvider
import com.thesis.fursight.core.model.AuthenticatedUser
import com.thesis.fursight.feature.users.data.local.UserPreferencesStore
import com.thesis.fursight.feature.users.domain.model.AuthProvider
import com.thesis.fursight.feature.users.domain.model.UserPreferences
import com.thesis.fursight.feature.users.domain.model.UserProfile
import com.thesis.fursight.feature.users.domain.repository.UserProfileRepository
import com.thesis.fursight.test.MainDispatcherRule
import com.thesis.fursight.test.testProfile
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ProfileViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val profileFlow = MutableStateFlow<UserProfile?>(null)
    private val currentUserProvider = mockk<CurrentUserProvider>()
    private val repository = mockk<UserProfileRepository>().also { repository ->
        every { repository.profile } returns profileFlow
    }
    private val preferencesStore = mockk<UserPreferencesStore>().also { store ->
        every { store.preferences } returns MutableStateFlow(UserPreferences())
    }

    private fun viewModel() =
        ProfileViewModel(currentUserProvider, repository, preferencesStore)

    @Test
    fun `should expose cached profile`() = runTest {
        val profile = testProfile()
        profileFlow.value = profile
        every { currentUserProvider.getCurrentUser() } returns null
        val viewModel = viewModel()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.state.collect()
        }
        advanceUntilIdle()

        assertEquals(profile, viewModel.state.value.profile)
    }

    @Test
    fun `should complete refresh without repository call when no user exists`() = runTest {
        every { currentUserProvider.getCurrentUser() } returns null
        var completed = false
        val viewModel = viewModel()

        viewModel.refreshUserProfile { completed = true }
        advanceUntilIdle()

        assertTrue(completed)
        coVerify(exactly = 0) { repository.getUserProfile(any()) }
    }

    @Test
    fun `should cache and upsert Google profile`() = runTest {
        every { currentUserProvider.getCurrentUser() } returns
            AuthenticatedUser("user-1", "user@example.com")
        coEvery { repository.cacheUserProfile(any()) } returns Unit
        coEvery { repository.upsertUserProfile(any()) } returns Result.success(Unit)
        var completed = false
        val viewModel = viewModel()

        viewModel.saveGoogleUserProfile(
            displayName = "Google User",
            avatarUrl = "https://example.com/avatar.jpg",
            onComplete = { completed = true }
        )
        advanceUntilIdle()

        assertTrue(completed)
        coVerify(exactly = 1) {
            repository.cacheUserProfile(match {
                it.id == "user-1" &&
                    it.authProvider == AuthProvider.GOOGLE &&
                    it.displayName == "Google User"
            })
        }
        coVerify(exactly = 1) { repository.upsertUserProfile(any()) }
    }

    @Test
    fun `should expose display name update failure`() = runTest {
        every { currentUserProvider.getCurrentUser() } returns
            AuthenticatedUser("user-1", "user@example.com")
        coEvery { repository.updateDisplayName("user-1", "New Name") } returns
            Result.failure(IllegalStateException("offline"))
        var succeeded: Boolean? = null
        val viewModel = viewModel()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.state.collect()
        }

        viewModel.updateDisplayName("New Name") { succeeded = it }
        advanceUntilIdle()

        assertFalse(succeeded ?: true)
        assertEquals("Failed to update display name.", viewModel.state.value.errorMessage)
        assertFalse(viewModel.state.value.isLoading)
    }

    @Test
    fun `should complete blank display name update without failure`() = runTest {
        every { currentUserProvider.getCurrentUser() } returns
            AuthenticatedUser("user-1", "user@example.com")
        coEvery { repository.updateDisplayName("user-1", "   ") } returns
            Result.success(Unit)
        coEvery { repository.getUserProfile("user-1") } returns Result.success(testProfile())
        var succeeded: Boolean? = null
        val viewModel = viewModel()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.state.collect()
        }

        viewModel.updateDisplayName("   ") { succeeded = it }
        advanceUntilIdle()

        assertTrue(succeeded ?: false)
        assertNull(viewModel.state.value.errorMessage)
        assertFalse(viewModel.state.value.isLoading)
    }

    @Test
    fun `should upload avatar update URL and refresh profile`() = runTest {
        every { currentUserProvider.getCurrentUser() } returns
            AuthenticatedUser("user-1", "user@example.com")
        coEvery { repository.uploadAvatar("user-1", "content://image") } returns
            Result.success("https://example.com/avatar.jpg")
        coEvery {
            repository.updateAvatarUrl("user-1", "https://example.com/avatar.jpg")
        } returns Result.success(Unit)
        coEvery { repository.getUserProfile("user-1") } returns Result.success(testProfile())
        var result: String? = null
        val viewModel = viewModel()

        viewModel.uploadAvatar("content://image") { result = it }
        advanceUntilIdle()

        assertEquals("https://example.com/avatar.jpg", result)
        coVerify(exactly = 1) { repository.getUserProfile("user-1") }
    }

    @Test
    fun `should clear cached profile after successful account deletion`() = runTest {
        every { currentUserProvider.getCurrentUser() } returns
            AuthenticatedUser("user-1", "user@example.com")
        coEvery { repository.deleteAccount() } returns Result.success(Unit)
        coEvery { repository.clearCachedProfile() } returns Unit
        var succeeded: Boolean? = null
        val viewModel = viewModel()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.state.collect()
        }

        viewModel.deleteAccount { succeeded = it }
        advanceUntilIdle()

        assertTrue(succeeded ?: false)
        assertNull(viewModel.state.value.errorMessage)
        assertFalse(viewModel.state.value.isLoading)
        coVerify(exactly = 1) { repository.deleteAccount() }
        coVerify(exactly = 1) { repository.clearCachedProfile() }
    }

    @Test
    fun `should keep profile and expose error when account deletion fails`() = runTest {
        every { currentUserProvider.getCurrentUser() } returns
            AuthenticatedUser("user-1", "user@example.com")
        coEvery { repository.deleteAccount() } returns
            Result.failure(IllegalStateException("offline"))
        var succeeded: Boolean? = null
        val viewModel = viewModel()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.state.collect()
        }

        viewModel.deleteAccount { succeeded = it }
        advanceUntilIdle()

        assertFalse(succeeded ?: true)
        assertEquals(
            "Your account could not be deleted. Please try again.",
            viewModel.state.value.errorMessage
        )
        assertFalse(viewModel.state.value.isLoading)
        coVerify(exactly = 0) { repository.clearCachedProfile() }
    }

    @Test
    fun `should persist updated preferences`() = runTest {
        coEvery { preferencesStore.save(any()) } returns Unit
        val viewModel = viewModel()

        viewModel.updatePreferences(
            UserPreferences(
                notificationsEnabled = false,
                remindersEnabled = true,
                aiSuggestionsEnabled = false
            )
        )
        advanceUntilIdle()

        coVerify(exactly = 1) {
            preferencesStore.save(
                UserPreferences(
                    notificationsEnabled = false,
                    remindersEnabled = true,
                    aiSuggestionsEnabled = false
                )
            )
        }
    }

    @Test
    fun `should expose stored preferences as defaults`() = runTest {
        val viewModel = viewModel()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.preferences.collect()
        }

        assertTrue(viewModel.preferences.value.notificationsEnabled)
        assertTrue(viewModel.preferences.value.remindersEnabled)
        assertTrue(viewModel.preferences.value.aiSuggestionsEnabled)
    }

    @Test
    fun `should clear profile and error`() = runTest {
        every { currentUserProvider.getCurrentUser() } returns null
        coEvery { repository.clearCachedProfile() } returns Unit
        val viewModel = viewModel()

        viewModel.clearUserProfile()
        viewModel.clearError()
        advanceUntilIdle()

        coVerify(exactly = 1) { repository.clearCachedProfile() }
        assertNull(viewModel.state.value.errorMessage)
    }
}
