package com.thesis.fursight.feature.auth.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thesis.fursight.feature.auth.domain.repository.AuthRepository
import com.thesis.fursight.feature.auth.presentation.state.EmailAuthStep
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch


class AuthViewModel(
    private val authRepository: AuthRepository
) : ViewModel() {


    private val _inMemorySession = MutableStateFlow<String?>(null)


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
    val pendingEmailForOtp: StateFlow<String?> = _pendingEmailForOtp.asStateFlow()


    private val _pendingLinkingEmail = MutableStateFlow<String?>(null)
    val pendingLinkingEmail: StateFlow<String?> = _pendingLinkingEmail.asStateFlow()


    private val _pendingPasswordResetEmail = MutableStateFlow<String?>(null)
    val pendingPasswordResetEmail: StateFlow<String?> = _pendingPasswordResetEmail.asStateFlow()


    private val _hasPassword = MutableStateFlow(false)
    val hasPassword: StateFlow<Boolean> = _hasPassword.asStateFlow()

    init {

        viewModelScope.launch {
            val restored = authRepository.restoreSavedSession()
            _isLoggedIn.value = restored
            if (restored) {
                val fromMetadata = authRepository.getHasPasswordFromMetadata()
                val fromIdentity = authRepository.hasPassword()
                _hasPassword.value = fromMetadata || fromIdentity
            }
            _isSessionChecked.value = true
        }
    }


    suspend fun saveSession(sessionJson: String, rememberMe: Boolean) {
        authRepository.saveSession(sessionJson, rememberMe)
        _inMemorySession.value = if (rememberMe) null else sessionJson
        _isLoggedIn.value = true
    }


    fun refreshPasswordStatus() {
        viewModelScope.launch {

            val fromMetadata = authRepository.getHasPasswordFromMetadata()
            val fromIdentity = authRepository.hasPassword()
            _hasPassword.value = fromMetadata || fromIdentity
        }
    }


    fun isGoogleUser(): Boolean {
        return authRepository.isGoogleUser()
    }


    fun signIn(email: String, password: String, rememberMe: Boolean = false, onSuccess: () -> Unit, onNeedsVerification: () -> Unit = {}) {
        viewModelScope.launch {
            _isLoading.value = true
            _authError.value = null


            val providerCheck = authRepository.checkEmailProvider(email)
            var isGoogleOnly = false
            providerCheck.onSuccess { providerInfo ->
                isGoogleOnly = providerInfo.exists &&
                    "google" in providerInfo.providers &&
                    "email" !in providerInfo.providers
            }


            if (isGoogleOnly) {
                val testResult = authRepository.signIn(email, password)
                testResult
                    .onSuccess {

                        val sessionJson = authRepository.serializeCurrentSession()
                        if (sessionJson != null) {
                            saveSession(sessionJson, rememberMe)
                        }
                        _hasPassword.value = true
                        _isLoading.value = false
                        onSuccess()
                        return@launch
                    }
                    .onFailure { error ->

                        val errorMsg = error.message ?: ""
                        if (errorMsg.contains("Invalid login credentials", ignoreCase = true) ||
                            errorMsg.contains("invalid grant", ignoreCase = true)) {

                            _authError.value = "This email uses Google Sign-In. Please tap 'Continue with Google'."
                            _isLoading.value = false
                            return@launch
                        }

                    }
            }


            try {
                val result = authRepository.signInWithVerificationCheck(email, password)

                when (result) {
                    is AuthRepository.SignInResult.Success -> {
                        val sessionJson = authRepository.serializeCurrentSession()
                        if (sessionJson != null) {
                            saveSession(sessionJson, rememberMe)
                        }
                        _hasPassword.value = true
                        onSuccess()
                    }
                    is AuthRepository.SignInResult.NeedsVerification -> {
                        _pendingEmailForOtp.value = email
                        _emailAuthStep.value = EmailAuthStep.LoginNeedsVerification
                        authRepository.resendConfirmationEmail(email)
                        onNeedsVerification()
                    }
                }
            } catch (e: Exception) {
                _authError.value = e.message ?: "Sign in failed"
            }

            _isLoading.value = false
        }
    }


    fun signUp(email: String, password: String, onOtpSent: () -> Unit) {
        viewModelScope.launch {
            _isLoading.value = true
            _authError.value = null


            val providerCheck = authRepository.checkEmailProvider(email)
            var shouldProceed = true

            providerCheck.onSuccess { providerInfo ->

                if (providerInfo.exists &&
                    "google" in providerInfo.providers &&
                    "email" !in providerInfo.providers) {

                    _authError.value = "This email is already linked to a Google account. Please use Google Sign-In."
                    _isLoading.value = false
                    shouldProceed = false
                    return@onSuccess
                }

                if (providerInfo.exists &&
                    "email" in providerInfo.providers &&
                    providerInfo.isVerified) {

                    _authError.value = "An account with this email already exists. Please log in instead."
                    _isLoading.value = false
                    shouldProceed = false
                    return@onSuccess
                }


            }.onFailure {

                _authError.value = "Unable to verify email availability. Please check your connection and try again."
                _isLoading.value = false
                shouldProceed = false
            }


            if (!shouldProceed) {
                return@launch
            }


            when (val signUpResult = authRepository.signUpWithVerificationCheck(email, password)) {
                is AuthRepository.SignUpResult.Success -> {
                    _pendingEmailForOtp.value = email
                    _emailAuthStep.value = EmailAuthStep.RegistrationOtp
                    onOtpSent()
                }
                is AuthRepository.SignUpResult.NeedsVerification -> {
                    _pendingEmailForOtp.value = email
                    _emailAuthStep.value = EmailAuthStep.RegistrationOtp
                    onOtpSent()
                }
                is AuthRepository.SignUpResult.Error -> {
                    val errorMessage = signUpResult.throwable.message ?: ""
                    _authError.value = errorMessage
                }
            }

            _isLoading.value = false
        }
    }


    fun verifyRegistrationOtp(otp: String, onSuccess: () -> Unit) {
        val email = _pendingEmailForOtp.value ?: return

        viewModelScope.launch {
            _isLoading.value = true
            _authError.value = null

            val result = authRepository.verifyOtp(email, otp)

            result
                .onSuccess {
                    val sessionJson = authRepository.serializeCurrentSession()
                    if (sessionJson != null) {
                        saveSession(sessionJson, true)
                    }
                    _emailAuthStep.value = EmailAuthStep.Complete
                    _pendingEmailForOtp.value = null
                    onSuccess()
                }
                .onFailure { error ->
                    _authError.value = error.message ?: "Verification code is incorrect"
                }

            _isLoading.value = false
        }
    }


    fun resendRegistrationOtp() {
        val email = _pendingEmailForOtp.value ?: return

        viewModelScope.launch {
            _isLoading.value = true
            _authError.value = null

            val result = authRepository.resendConfirmationEmail(email)
            result
                .onSuccess {
                }
                .onFailure { error ->
                    _authError.value = error.message ?: "Failed to resend verification code"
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
        _authError.value = null
        _isLoading.value = false
    }


    fun logout() {
        viewModelScope.launch {
            authRepository.signOut()
            _inMemorySession.value = null
            _isLoggedIn.value = false
            resetAuthState()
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
        ) -> Unit,
        onLinkingRequired: ((email: String) -> Unit)? = null
    ) {
        viewModelScope.launch {
            _isLoading.value = true
            _authError.value = null

            val result = authRepository.signInWithGoogle()

            result
                .onSuccess { googleSignInResult ->
                    val sessionJson = authRepository.serializeCurrentSession()
                    if (sessionJson != null) {
                        saveSession(sessionJson, rememberMe)
                    }

                    val fromMetadata =
                        authRepository.getHasPasswordFromMetadata()
                    val fromIdentity =
                        authRepository.hasPassword()

                    _hasPassword.value =
                        fromMetadata || fromIdentity


                    onSuccess(
                        googleSignInResult.displayName,
                        googleSignInResult.avatarUrl
                    )
                }
                .onFailure { error ->

                    val errorMessage = error.message ?: ""
                    if (
                        authRepository
                            .isUserAlreadyRegisteredError(error)
                    ) {
                        handleGoogleSignInConflict(
                            error = error,
                            onLinkingRequired = onLinkingRequired
                        )
                    } else {
                        _authError.value = errorMessage
                    }
                }

            _isLoading.value = false
        }
    }


    private suspend fun handleGoogleSignInConflict(
        error: Throwable,
        onLinkingRequired: ((email: String) -> Unit)?
    ) {


        _authError.value = "An account already exists with this email. Checking verification status..."
    }


    fun verifyPasswordAndLinkGoogle(
        email: String,
        password: String,
        onComplete: (Boolean, String?) -> Unit
    ) {
        viewModelScope.launch {
            _isLoading.value = true
            _authError.value = null


            val providerCheck = authRepository.checkEmailProvider(email)
            providerCheck.onSuccess { providerInfo ->
                if (!providerInfo.isVerified) {
                    _authError.value = "Please verify your email first. Check your inbox for the OTP code."
                            _pendingEmailForOtp.value = email
                    onComplete(false, "Email not verified")
                    _isLoading.value = false
                    return@launch
                }


                val signInResult = authRepository.signIn(email, password)
                signInResult
                    .onSuccess {

                        val linkResult = authRepository.linkGoogleIdentity()
                        linkResult
                            .onSuccess {
                                _pendingLinkingEmail.value = null
                                _authError.value = "Your Google account has been connected."
                                val sessionJson = authRepository.serializeCurrentSession()
                                if (sessionJson != null) {
                                    saveSession(sessionJson, true)
                                }
                                onComplete(true, null)
                            }
                            .onFailure { linkError ->
                                _authError.value = "Failed to connect Google account. Please try again."
                                onComplete(false, linkError.message)
                            }
                    }
                    .onFailure { signInError ->
                        _authError.value = "Incorrect password. Please try again."
                        onComplete(false, "Incorrect password")
                    }
            }.onFailure { checkError ->
                _authError.value = "Unable to verify account. Please try again."
                onComplete(false, checkError.message)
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

            if (newPassword.length < 6) {
                onComplete(false, "Password must be at least 6 characters")
                return@launch
            }

            _isLoading.value = true
            _authError.value = null


            if (currentPassword != null) {
                val user = authRepository.getCurrentUser()
                val userEmail = user?.email
                if (user == null || userEmail.isNullOrBlank()) {
                    _isLoading.value = false
                    onComplete(false, "No authenticated user")
                    return@launch
                }


                val verifyResult = authRepository.signIn(userEmail, currentPassword)
                verifyResult.onFailure { error ->
                    _isLoading.value = false
                    val errorMsg = error.message ?: ""
                    if (errorMsg.contains("Invalid login credentials", ignoreCase = true) ||
                        errorMsg.contains("invalid grant", ignoreCase = true)) {
                        onComplete(false, "Current password is incorrect")
                    } else {
                        onComplete(false, "Failed to verify password: $errorMsg")
                    }
                    return@launch
                }
            }


            val result = authRepository.updatePasswordWithMetadata(newPassword)
            result
                .onSuccess {

                    _hasPassword.value = true
                    _authError.value = if (currentPassword != null) "Password changed successfully" else "Password added. You can now log in with email and password."
                    onComplete(true, null)
                }
                .onFailure { error ->
                    val errorMsg = error.message ?: "Failed to update password"
                    _authError.value = errorMsg
                    onComplete(false, errorMsg)
                }

            _isLoading.value = false
        }
    }


    fun sendPasswordResetEmail(email: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _isLoading.value = true
            _authError.value = null


            val providerCheck = authRepository.checkEmailProvider(email)

            providerCheck.onSuccess { providerInfo ->
                when {
                    !providerInfo.exists -> {


                        onSuccess()
                    }
                    providerInfo.exists && "email" !in providerInfo.providers -> {

                        _authError.value = "This email uses Google Sign-In. Please use Google Sign-In instead."
                        _isLoading.value = false
                        return@launch
                    }
                    else -> {

                        val result = authRepository.sendPasswordResetEmail(email)
                        result
                            .onSuccess {
                                _pendingPasswordResetEmail.value = email
                                onSuccess()
                            }
                            .onFailure { error ->
                                _authError.value = error.message ?: "Failed to send reset email"
                            }
                    }
                }
            }.onFailure { error ->


                val result = authRepository.sendPasswordResetEmail(email)
                result
                    .onSuccess {
                        _pendingPasswordResetEmail.value = email
                        onSuccess()
                    }
                    .onFailure { sendError ->
                        _authError.value = sendError.message ?: "Failed to send reset email"
                    }
            }

            _isLoading.value = false
        }
    }


    fun verifyPasswordResetOtp(otp: String, onSuccess: () -> Unit) {
        val email = _pendingPasswordResetEmail.value
        if (email == null) {
            _authError.value = "No pending password reset found. Please start over."
            return
        }

        viewModelScope.launch {
            _isLoading.value = true
            _authError.value = null

            val result = authRepository.verifyPasswordResetOtp(email, otp)

            result
                .onSuccess {


                    onSuccess()
                }
                .onFailure { error ->
                    _authError.value = error.message ?: "Invalid verification code"
                }

            _isLoading.value = false
        }
    }


    fun updatePasswordAfterReset(newPassword: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _isLoading.value = true
            _authError.value = null


            if (newPassword.length < 6) {
                _authError.value = "Password must be at least 6 characters"
                _isLoading.value = false
                return@launch
            }

            val result = authRepository.updatePasswordAfterReset(newPassword)

            result
                .onSuccess {

                    _pendingPasswordResetEmail.value = null


                    onSuccess()
                }
                .onFailure { error ->
                    _authError.value = error.message ?: "Failed to update password"
                }

            _isLoading.value = false
        }
    }


    fun cancelPasswordReset() {
        _pendingPasswordResetEmail.value = null
        _authError.value = null
    }
}
