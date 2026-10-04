package com.thesis.fursight.feature.auth.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thesis.fursight.core.security.EmailPolicy
import com.thesis.fursight.core.security.PasswordPolicy
import com.thesis.fursight.feature.auth.domain.repository.AuthRepository
import com.thesis.fursight.feature.auth.presentation.state.EmailAuthStep
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

private const val SIGN_IN_PUBLIC_ERROR =
    "Unable to sign in with those credentials."

private const val SIGN_UP_PUBLIC_ERROR =
    "Unable to create the account. " +
        "Try signing in or resetting your password."

private const val GOOGLE_SIGN_IN_PUBLIC_ERROR =
    "Unable to continue with Google. " +
        "Sign in another way or try again."

private const val SESSION_PERSISTENCE_PUBLIC_ERROR =
    "Unable to complete sign in securely. Please try again."

private const val PASSWORD_RESET_PUBLIC_MESSAGE =
    "If an account exists for this email, " +
        "password reset instructions have been sent."

class AuthViewModel(
    private val authRepository: AuthRepository
) : ViewModel() {
    private val _isLoggedIn = MutableStateFlow(false)
    val isLoggedIn: StateFlow<Boolean> = _isLoggedIn.asStateFlow()

    private val _isSessionChecked = MutableStateFlow(false)
    val isSessionChecked: StateFlow<Boolean> = _isSessionChecked.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _authError = MutableStateFlow<String?>(null)
    val authError: StateFlow<String?> = _authError.asStateFlow()

    private val _emailAuthStep = MutableStateFlow(EmailAuthStep.None)
    val emailAuthStep: StateFlow<EmailAuthStep> = _emailAuthStep.asStateFlow()

    private val _pendingEmailForOtp = MutableStateFlow<String?>(null)
    val pendingEmailForOtp: StateFlow<String?> =
        _pendingEmailForOtp.asStateFlow()

    private val _pendingLinkingEmail = MutableStateFlow<String?>(null)
    val pendingLinkingEmail: StateFlow<String?> =
        _pendingLinkingEmail.asStateFlow()

    private val _pendingPasswordResetEmail = MutableStateFlow<String?>(null)
    val pendingPasswordResetEmail: StateFlow<String?> =
        _pendingPasswordResetEmail.asStateFlow()

    private val _hasPassword = MutableStateFlow(false)
    val hasPassword: StateFlow<Boolean> = _hasPassword.asStateFlow()

    init {
        viewModelScope.launch {
            val restored = authRepository.restoreSavedSession()
            _isLoggedIn.value = restored
            if (restored) {
                refreshPasswordStatusInternal()
            }
            _isSessionChecked.value = true
        }
    }

    fun refreshPasswordStatus() {
        viewModelScope.launch {
            refreshPasswordStatusInternal()
        }
    }

    fun isGoogleUser(): Boolean = authRepository.isGoogleUser()

    @Suppress("LongParameterList")
    fun signIn(
        email: String,
        password: String,
        rememberMe: Boolean = false,
        onSuccess: () -> Unit,
        onNeedsVerification: () -> Unit = {}
    ) {
        viewModelScope.launch {
            if (EmailPolicy.validationError(email) != null) return@launch

            _isLoading.value = true
            _authError.value = null

            authRepository.signIn(email, password)
                .onSuccess {
                    if (activateCurrentSession(rememberMe)) {
                        _hasPassword.value = true
                        onSuccess()
                    }
                }
                .onFailure {
                    _authError.value = SIGN_IN_PUBLIC_ERROR
                }

            _isLoading.value = false
        }
    }

    fun signUp(
        email: String,
        password: String,
        onOtpSent: () -> Unit
    ) {
        viewModelScope.launch {
            if (EmailPolicy.validationError(email) != null) return@launch

            val passwordError = PasswordPolicy.validationError(password)
            if (passwordError != null) {
                _authError.value = passwordError
                return@launch
            }

            _isLoading.value = true
            _authError.value = null

            authRepository.signUp(email, password)
                .onSuccess {
                    _pendingEmailForOtp.value = email
                    _emailAuthStep.value = EmailAuthStep.RegistrationOtp
                    onOtpSent()
                }
                .onFailure {
                    _authError.value = SIGN_UP_PUBLIC_ERROR
                }

            _isLoading.value = false
        }
    }

    fun verifyRegistrationOtp(
        otp: String,
        onSuccess: () -> Unit
    ) {
        val email = _pendingEmailForOtp.value ?: return

        viewModelScope.launch {
            _isLoading.value = true
            _authError.value = null

            authRepository.verifyOtp(email, otp)
                .onSuccess {
                    if (activateCurrentSession(rememberMe = true)) {
                        _emailAuthStep.value = EmailAuthStep.Complete
                        _pendingEmailForOtp.value = null
                        onSuccess()
                    }
                }
                .onFailure { error ->
                    _authError.value =
                        error.message ?: "Verification code is incorrect"
                }

            _isLoading.value = false
        }
    }

    fun resendRegistrationOtp() {
        val email = _pendingEmailForOtp.value ?: return

        viewModelScope.launch {
            _isLoading.value = true
            _authError.value = null

            authRepository.resendConfirmationEmail(email)
                .onFailure { error ->
                    _authError.value =
                        error.message ?: "Failed to resend verification code"
                }

            _isLoading.value = false
        }
    }

    fun resetEmailAuth() {
        _emailAuthStep.value = EmailAuthStep.None
        _pendingEmailForOtp.value = null
        _authError.value = null
    }

    fun resetAuthState() {
        _emailAuthStep.value = EmailAuthStep.None
        _pendingEmailForOtp.value = null
        _pendingLinkingEmail.value = null
        _pendingPasswordResetEmail.value = null
        _authError.value = null
        _isLoading.value = false
    }

    fun logout(onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            authRepository.signOut()
            _isLoggedIn.value = false
            _hasPassword.value = false
            resetAuthState()
            onComplete()
        }
    }

    fun clearError() {
        _authError.value = null
    }

    fun signInWithGoogle(
        rememberMe: Boolean = false,
        onSuccess: (
            displayName: String?,
            avatarUrl: String?
        ) -> Unit
    ) {
        viewModelScope.launch {
            _isLoading.value = true
            _authError.value = null

            authRepository.signInWithGoogle()
                .onSuccess { googleSignInResult ->
                    if (activateCurrentSession(rememberMe)) {
                        refreshPasswordStatusInternal()
                        onSuccess(
                            googleSignInResult.displayName,
                            googleSignInResult.avatarUrl
                        )
                    }
                }
                .onFailure {
                    _pendingLinkingEmail.value = null
                    _authError.value = GOOGLE_SIGN_IN_PUBLIC_ERROR
                }

            _isLoading.value = false
        }
    }

    fun verifyPasswordAndLinkGoogle(
        email: String,
        password: String,
        onComplete: (Boolean, String?) -> Unit
    ) {
        viewModelScope.launch {
            _isLoading.value = true
            _authError.value = null

            authRepository.signIn(email, password)
                .onSuccess {
                    authRepository.linkGoogleIdentity()
                        .onSuccess {
                            if (activateCurrentSession(rememberMe = true)) {
                                _pendingLinkingEmail.value = null
                                _authError.value =
                                    "Your Google account has been connected."
                                onComplete(true, null)
                            } else {
                                onComplete(false, SESSION_PERSISTENCE_PUBLIC_ERROR)
                            }
                        }
                        .onFailure { linkError ->
                            _authError.value =
                                "Failed to connect Google account. Please try again."
                            onComplete(false, linkError.message)
                        }
                }
                .onFailure {
                    _authError.value = "Incorrect password. Please try again."
                    onComplete(false, "Incorrect password")
                }

            _isLoading.value = false
        }
    }

    fun cancelAccountLinking() {
        _pendingLinkingEmail.value = null
        _authError.value = null
    }

    fun addPasswordToGoogleAccount(
        currentPassword: String? = null,
        newPassword: String,
        onComplete: (Boolean, String?) -> Unit
    ) {
        viewModelScope.launch {
            val passwordError = PasswordPolicy.validationError(newPassword)
            if (passwordError != null) {
                onComplete(false, passwordError)
                return@launch
            }

            _isLoading.value = true
            _authError.value = null

            if (currentPassword != null) {
                val user = authRepository.getCurrentUser()
                val userEmail = user?.email
                if (userEmail.isNullOrBlank()) {
                    _isLoading.value = false
                    onComplete(false, "No authenticated user")
                    return@launch
                }

                val verifyResult =
                    authRepository.signIn(userEmail, currentPassword)
                verifyResult.onFailure { error ->
                    _isLoading.value = false
                    val errorMessage = error.message.orEmpty()
                    if (
                        errorMessage.contains(
                            "Invalid login credentials",
                            ignoreCase = true
                        ) || errorMessage.contains(
                            "invalid grant",
                            ignoreCase = true
                        )
                    ) {
                        onComplete(false, "Current password is incorrect")
                    } else {
                        onComplete(
                            false,
                            "Failed to verify password: $errorMessage"
                        )
                    }
                    return@launch
                }
            }

            authRepository.updatePasswordWithMetadata(newPassword)
                .onSuccess {
                    _hasPassword.value = true
                    _authError.value = if (currentPassword != null) {
                        "Password changed successfully"
                    } else {
                        "Password added. You can now log in with email and password."
                    }
                    onComplete(true, null)
                }
                .onFailure { error ->
                    val errorMessage =
                        error.message ?: "Failed to update password"
                    _authError.value = errorMessage
                    onComplete(false, errorMessage)
                }

            _isLoading.value = false
        }
    }

    fun sendPasswordResetEmail(
        email: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            val normalizedEmail = email.trim()
            if (EmailPolicy.validationError(normalizedEmail) != null) return@launch

            _isLoading.value = true
            _authError.value = null

            authRepository.sendPasswordResetEmail(normalizedEmail)

            _pendingPasswordResetEmail.value = normalizedEmail
            _authError.value = PASSWORD_RESET_PUBLIC_MESSAGE
            _isLoading.value = false
            onSuccess()
        }
    }

    fun verifyPasswordResetOtp(
        otp: String,
        onSuccess: () -> Unit
    ) {
        val email = _pendingPasswordResetEmail.value
        if (email == null) {
            _authError.value =
                "No pending password reset found. Please start over."
            return
        }

        viewModelScope.launch {
            _isLoading.value = true
            _authError.value = null

            authRepository.verifyPasswordResetOtp(email, otp)
                .onSuccess { onSuccess() }
                .onFailure { error ->
                    _authError.value =
                        error.message ?: "Invalid verification code"
                }

            _isLoading.value = false
        }
    }

    fun updatePasswordAfterReset(
        newPassword: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _isLoading.value = true
            _authError.value = null

            val passwordError = PasswordPolicy.validationError(newPassword)
            if (passwordError != null) {
                _authError.value = passwordError
                _isLoading.value = false
                return@launch
            }

            authRepository.updatePasswordAfterReset(newPassword)
                .onSuccess {
                    _pendingPasswordResetEmail.value = null
                    _isLoggedIn.value = false
                    _hasPassword.value = false
                    onSuccess()
                }
                .onFailure { error ->
                    _authError.value =
                        error.message ?: "Failed to update password"
                }

            _isLoading.value = false
        }
    }

    fun cancelPasswordReset() {
        _pendingPasswordResetEmail.value = null
        _authError.value = null
    }

    private suspend fun activateCurrentSession(
        rememberMe: Boolean
    ): Boolean {
        val persistenceResult =
            authRepository.setSessionPersistence(rememberMe)

        if (persistenceResult.isSuccess) {
            _isLoggedIn.value = true
            return true
        }

        authRepository.signOut()
        _isLoggedIn.value = false
        _hasPassword.value = false
        _authError.value = SESSION_PERSISTENCE_PUBLIC_ERROR
        return false
    }

    private fun refreshPasswordStatusInternal() {
        val fromMetadata = authRepository.getHasPasswordFromMetadata()
        val fromIdentity = authRepository.hasPassword()
        _hasPassword.value = fromMetadata || fromIdentity
    }
}
