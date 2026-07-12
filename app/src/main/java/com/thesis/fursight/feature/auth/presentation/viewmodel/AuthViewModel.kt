package com.thesis.fursight.feature.auth.presentation.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thesis.fursight.feature.auth.data.remote.GoogleSignInManager
import com.thesis.fursight.feature.users.domain.model.UserProfileStore
import com.thesis.fursight.feature.auth.data.remote.SupabaseAuthDataSource
import com.thesis.fursight.feature.auth.domain.model.AuthProvider
import com.thesis.fursight.feature.users.domain.model.UserProfile
import com.thesis.fursight.feature.auth.domain.repository.AuthRepository
import com.thesis.fursight.feature.auth.presentation.state.AuthStep
import com.thesis.fursight.feature.auth.presentation.state.AuthUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * ViewModel for authentication operations.
 * Uses domain-layer [AuthRepository] and follows Clean Architecture.
 */
class AuthViewModel(
    private val authRepository: AuthRepository,
    private val authDataSource: SupabaseAuthDataSource,
    private val profileStore: UserProfileStore
) : ViewModel() {

    private val _uiState = MutableStateFlow<AuthUiState>(AuthUiState.Idle)
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    private val _authStep = MutableStateFlow(AuthStep.None)
    val authStep: StateFlow<AuthStep> = _authStep.asStateFlow()

    private val _pendingEmail = MutableStateFlow<String?>(null)
    val pendingEmail: StateFlow<String?> = _pendingEmail.asStateFlow()

    private val _isLoggedIn = MutableStateFlow(false)
    val isLoggedIn: StateFlow<Boolean> = _isLoggedIn.asStateFlow()

    private val _isSessionChecked = MutableStateFlow(false)
    val isSessionChecked: StateFlow<Boolean> = _isSessionChecked.asStateFlow()

    private val _userProfile = MutableStateFlow<UserProfile?>(null)
    val userProfile: StateFlow<UserProfile?> = _userProfile.asStateFlow()

    private val _hasPassword = MutableStateFlow(false)
    val hasPassword: StateFlow<Boolean> = _hasPassword.asStateFlow()

    init {
        checkExistingSession()
    }

    private fun checkExistingSession() {
        viewModelScope.launch {
            val sessionJson = authRepository.serializeCurrentSession()
            if (sessionJson != null) {
                val restored = authRepository.restoreSession(sessionJson)
                if (restored) {
                    _isLoggedIn.value = true
                    _hasPassword.value = authRepository.getHasPasswordFromMetadata() || authRepository.hasPassword()
                }
            }
            _isSessionChecked.value = true
        }
    }

    fun signIn(email: String, password: String, rememberMe: Boolean, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _uiState.value = AuthUiState.Loading

            try {
                val result = authRepository.signIn(email, password)
                result.onSuccess {
                    val sessionJson = authRepository.serializeCurrentSession()
                    if (sessionJson != null) {
                        authRepository.saveSession(sessionJson, rememberMe)
                    }
                    _hasPassword.value = true
                    _isLoggedIn.value = true
                    refreshUserProfile()
                    _uiState.value = AuthUiState.Success()
                    onSuccess()
                }.onFailure { error ->
                    _uiState.value = AuthUiState.Error(error.message ?: "Sign in failed")
                }
            } catch (e: Exception) {
                _uiState.value = AuthUiState.Error(e.message ?: "Sign in failed")
            }
        }
    }

    fun signUp(email: String, password: String, onOtpSent: () -> Unit) {
        viewModelScope.launch {
            _uiState.value = AuthUiState.Loading

            val result = authRepository.signUp(email, password)
            result.onSuccess {
                _pendingEmail.value = email
                _authStep.value = AuthStep.RegistrationOtp
                onOtpSent()
            }.onFailure { error ->
                _uiState.value = AuthUiState.Error(error.message ?: "Registration failed")
            }
        }
    }

    fun verifyOtp(otp: String, onSuccess: () -> Unit) {
        val email = _pendingEmail.value ?: return
        viewModelScope.launch {
            _uiState.value = AuthUiState.Loading

            val result = authRepository.verifyOtp(email, otp)
            result.onSuccess {
                val sessionJson = authRepository.serializeCurrentSession()
                if (sessionJson != null) {
                    authRepository.saveSession(sessionJson, true)
                }
                _authStep.value = AuthStep.Complete
                _pendingEmail.value = null
                _isLoggedIn.value = true
                onSuccess()
            }.onFailure { error ->
                _uiState.value = AuthUiState.Error(error.message ?: "Verification failed")
            }
        }
    }

    fun signOut() {
        viewModelScope.launch {
            authRepository.signOut()
            _isLoggedIn.value = false
            _userProfile.value = null
            _authStep.value = AuthStep.None
            _uiState.value = AuthUiState.Idle
        }
    }

    fun refreshUserProfile() {
        viewModelScope.launch {
            val userId = authRepository.getCurrentUserId() ?: return@launch
            val email = authRepository.getCurrentUserEmail()
            val provider = if (authRepository.isGoogleUser()) AuthProvider.GOOGLE else AuthProvider.EMAIL

            val profile = UserProfile(
                id = userId,
                displayName = null,
                avatarUrl = null,
                email = email,
                authProvider = provider
            )
            _userProfile.value = profile
            profileStore.saveUserProfile(
                com.thesis.fursight.feature.users.domain.model.UserProfile(
                    id = userId,
                    displayName = profile.displayName,
                    avatarUrl = profile.avatarUrl,
                    email = profile.email,
                    authProvider = if (provider == AuthProvider.GOOGLE) com.thesis.fursight.feature.auth.domain.model.AuthProvider.GOOGLE else com.thesis.fursight.feature.auth.domain.model.AuthProvider.EMAIL
                )
            )
        }
    }

    fun clearError() {
        _uiState.value = AuthUiState.Idle
    }
}