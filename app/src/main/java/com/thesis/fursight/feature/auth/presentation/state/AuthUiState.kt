package com.thesis.fursight.feature.auth.presentation.state

/**
 * UI state for the authentication screen.
 */
sealed class AuthUiState {
    data object Idle : AuthUiState()
    data object Loading : AuthUiState()
    data class Success(val message: String? = null) : AuthUiState()
    data class Error(val message: String) : AuthUiState()
}

/**
 * UI state for authentication flow step tracking.
 */
enum class AuthStep {
    None,
    RegistrationOtp,
    LoginNeedsVerification,
    Complete
}