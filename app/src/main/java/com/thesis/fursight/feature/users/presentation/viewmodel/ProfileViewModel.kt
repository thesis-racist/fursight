package com.thesis.fursight.feature.users.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thesis.fursight.core.domain.CurrentUserProvider
import com.thesis.fursight.feature.users.data.local.UserPreferencesStore
import com.thesis.fursight.feature.users.domain.model.AuthProvider
import com.thesis.fursight.feature.users.domain.model.UserPreferences
import com.thesis.fursight.feature.users.domain.model.UserProfile
import com.thesis.fursight.feature.users.domain.repository.UserProfileRepository
import com.thesis.fursight.feature.users.presentation.state.ProfileUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ProfileViewModel(
    private val currentUserProvider: CurrentUserProvider,
    private val profileRepository: UserProfileRepository,
    private val preferencesStore: UserPreferencesStore
) : ViewModel() {
    private val isLoading = MutableStateFlow(false)
    private val errorMessage = MutableStateFlow<String?>(null)

    val preferences: StateFlow<UserPreferences> = preferencesStore.preferences
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = UserPreferences()
        )

    val state: StateFlow<ProfileUiState> = combine(
        profileRepository.profile,
        isLoading,
        errorMessage
    ) { profile, loading, error ->
        ProfileUiState(profile, loading, error)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ProfileUiState()
    )

    fun refreshUserProfile(onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            val user = currentUserProvider.getCurrentUser()
            if (user == null) {
                onComplete()
                return@launch
            }
            profileRepository.getUserProfile(user.id)
                .onFailure { errorMessage.value = "Failed to refresh profile." }
            onComplete()
        }
    }

    fun saveGoogleUserProfile(
        displayName: String?,
        avatarUrl: String?,
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val user = currentUserProvider.getCurrentUser()
            if (user == null) {
                errorMessage.value = "Unable to load the signed-in account."
                onComplete()
                return@launch
            }
            val profile = UserProfile(
                id = user.id,
                displayName = displayName,
                avatarUrl = avatarUrl,
                email = user.email,
                authProvider = AuthProvider.GOOGLE
            )
            profileRepository.cacheUserProfile(profile)
            profileRepository.upsertUserProfile(profile)
                .onFailure { errorMessage.value = "Signed in, but the profile could not be saved." }
            onComplete()
        }
    }

    fun updateDisplayName(displayName: String, onComplete: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            val user = currentUserProvider.getCurrentUser()
            if (user == null) {
                errorMessage.value = "No authenticated user."
                onComplete(false)
                return@launch
            }
            isLoading.value = true
            profileRepository.updateDisplayName(user.id, displayName)
                .onSuccess {
                    refreshUserProfile {
                        isLoading.value = false
                        onComplete(true)
                    }
                }
                .onFailure {
                    isLoading.value = false
                    errorMessage.value = "Failed to update display name."
                    onComplete(false)
                }
        }
    }

    fun updatePreferences(preferences: UserPreferences) {
        viewModelScope.launch {
            preferencesStore.save(preferences)
        }
    }

    /**
     * Null until DataStore has answered, so the one-time permission sheet never flashes for
     * someone who already finished it; false shows the sheet, true never again.
     */
    val permissionSetupDone: StateFlow<Boolean?> by lazy {
        preferencesStore.permissionSetupDone.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    }

    fun markPermissionSetupDone() {
        viewModelScope.launch { preferencesStore.markPermissionSetupDone() }
    }

    /** The saved preferences as stored, not the screen's default before they load. */
    suspend fun loadPreferences(): UserPreferences = preferencesStore.preferences.first()

    fun uploadAvatar(imageUri: String, onComplete: (String?) -> Unit = {}) {
        viewModelScope.launch {
            val user = currentUserProvider.getCurrentUser()
            if (user == null) {
                errorMessage.value = "No authenticated user."
                onComplete(null)
                return@launch
            }
            isLoading.value = true
            profileRepository.uploadAvatar(user.id, imageUri)
                .onSuccess { publicUrl ->
                    profileRepository.updateAvatarUrl(user.id, publicUrl)
                        .onSuccess {
                            refreshUserProfile {
                                isLoading.value = false
                                onComplete(publicUrl)
                            }
                        }
                        .onFailure {
                            isLoading.value = false
                            errorMessage.value = "Failed to save avatar."
                            onComplete(null)
                        }
                }
                .onFailure { error ->
                    isLoading.value = false
                    errorMessage.value = error.message ?: "Failed to upload image."
                    onComplete(null)
                }
        }
    }

    fun deleteAccount(onComplete: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            val user = currentUserProvider.getCurrentUser()
            if (user == null) {
                errorMessage.value = "No authenticated user."
                onComplete(false)
                return@launch
            }
            isLoading.value = true
            profileRepository.deleteAccount()
                .onSuccess {
                    profileRepository.clearCachedProfile()
                    isLoading.value = false
                    onComplete(true)
                }
                .onFailure {
                    isLoading.value = false
                    errorMessage.value =
                        "Your account could not be deleted. Please try again."
                    onComplete(false)
                }
        }
    }

    fun clearUserProfile() {
        viewModelScope.launch { profileRepository.clearCachedProfile() }
    }

    fun clearError() {
        errorMessage.value = null
    }
}
