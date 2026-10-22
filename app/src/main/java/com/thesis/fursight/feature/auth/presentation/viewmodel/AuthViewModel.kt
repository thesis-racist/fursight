package com.thesis.fursight.feature.auth.presentation.viewmodel

import android.app.Activity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thesis.fursight.feature.auth.domain.model.AuthFailure
import com.thesis.fursight.feature.auth.domain.repository.AuthRepository
import com.thesis.fursight.feature.auth.presentation.state.EmailAuthStep
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

// ── User-facing message constants ────────────────────────────────────────────

private const val MSG_INVALID_CREDENTIALS =
    "Incorrect email or password. New here? Create an account."
private const val MSG_EMAIL_NOT_CONFIRMED =
    "Your email hasn't been verified yet. Check your inbox or resend the code."
private const val MSG_RATE_LIMITED =
    "Too many attempts. Please wait a moment and try again."
private const val MSG_NETWORK =
    "No internet connection. Check your connection and try again."

private const val MSG_SIGN_IN_FALLBACK =
    "Sign in failed. Please try again."
private const val MSG_SIGN_UP_FALLBACK =
    "Couldn't create the account. Please try again or sign in."
private const val MSG_WEAK_PASSWORD =
    "Password must be at least 8 characters."
private const val MSG_EMAIL_ALREADY_REGISTERED =
    "An account already exists with this email. Try signing in instead."

private const val MSG_OTP_INVALID =
    "That code is incorrect or has expired. Request a new one."
private const val MSG_OTP_RESEND_RATE_LIMITED =
    "Too many code requests. Please wait a moment before trying again."
private const val MSG_OTP_RESEND_FALLBACK =
    "Couldn't resend the code. Please try again."

private const val MSG_GOOGLE_FALLBACK =
    "Unable to continue with Google. Sign in another way or try again."

private const val MSG_SESSION_PERSISTENCE =
    "Unable to complete sign in securely. Please try again."

private const val MSG_NO_PENDING_REGISTRATION =
    "This verification has expired. Please register again or sign in."

private const val MSG_NO_PENDING_RESET =
    "No pending password reset found. Please start over."

private const val MSG_PASSWORD_RESET_SENT =
    "If an account exists for this email, password reset instructions have been sent."
private const val MSG_RESET_OTP_FALLBACK =
    "Invalid verification code. Please try again."
private const val MSG_UPDATE_PASSWORD_FALLBACK =
    "Couldn't update password. Please try again."

private const val MSG_CURRENT_PASSWORD_WRONG =
    "Current password is incorrect."
private const val MSG_PASSWORD_CHANGED =
    "Password changed successfully."
private const val MSG_PASSWORD_ADDED =
    "Password added. You can now sign in with email and password."
private const val MSG_PASSWORD_CHANGE_FALLBACK =
    "Couldn't update password. Please try again."

private const val MSG_LINK_WRONG_PASSWORD =
    "Incorrect password. Please try again."
private const val MSG_LINK_SUCCESS =
    "Your Google account has been connected."
private const val MSG_LINK_FALLBACK =
    "Failed to connect Google account. Please try again."

// ─────────────────────────────────────────────────────────────────────────────

/** Matches the hosted Auth email send interval (`max_frequency = "1m"`). */
private const val RESEND_COOLDOWN_SECONDS = 60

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

    /**
     * Neutral auth confirmations, kept separate from [authError] so a success
     * is never rendered with the error banner's failure treatment. Every
     * operation that clears the error channel clears this one too.
     */
    private val _authNotice = MutableStateFlow<String?>(null)
    val authNotice: StateFlow<String?> = _authNotice.asStateFlow()

    private val _emailAuthStep = MutableStateFlow(EmailAuthStep.None)
    val emailAuthStep: StateFlow<EmailAuthStep> = _emailAuthStep.asStateFlow()

    private val _pendingEmailForOtp = MutableStateFlow<String?>(null)
    val pendingEmailForOtp: StateFlow<String?> = _pendingEmailForOtp.asStateFlow()

    /**
     * Session-persistence choice for an in-flight signup. Held here rather than in
     * the UI because verification happens on a different screen after the
     * registration form is gone, mirroring how [_pendingEmailForOtp] carries the
     * signup email across the same step.
     */
    private val _pendingRememberMe = MutableStateFlow(false)

    private val _pendingLinkingEmail = MutableStateFlow<String?>(null)
    val pendingLinkingEmail: StateFlow<String?> = _pendingLinkingEmail.asStateFlow()

    private val _pendingPasswordResetEmail = MutableStateFlow<String?>(null)
    val pendingPasswordResetEmail: StateFlow<String?> =
        _pendingPasswordResetEmail.asStateFlow()

    private val _hasPassword = MutableStateFlow(false)
    val hasPassword: StateFlow<Boolean> = _hasPassword.asStateFlow()

    private val _resendSecondsRemaining = MutableStateFlow(0)
    val resendSecondsRemaining: StateFlow<Int> = _resendSecondsRemaining.asStateFlow()

    private var resendJob: Job? = null

    /**
     * Starts the client-side resend cooldown after any code is sent. GoTrue rejects
     * a second send inside the same window, so the countdown avoids a pointless
     * request and the resulting rate-limit message. The window is derived purely from
     * local send time and never from the server response, so it cannot disclose
     * whether an address is registered.
     */
    private fun startResendCooldown() {
        resendJob?.cancel()
        // Set synchronously so a second tap in the same frame is already blocked,
        // before the ticker coroutine gets a chance to run.
        _resendSecondsRemaining.value = RESEND_COOLDOWN_SECONDS
        resendJob = viewModelScope.launch {
            while (_resendSecondsRemaining.value > 0) {
                delay(1_000L)
                _resendSecondsRemaining.value -= 1
            }
        }
    }

    private fun clearResendCooldown() {
        resendJob?.cancel()
        resendJob = null
        _resendSecondsRemaining.value = 0
    }

    init {
        viewModelScope.launch {
            val restored = authRepository.restoreSavedSession()
            _isLoggedIn.value = restored
            if (restored) refreshPasswordStatusInternal()
            _isSessionChecked.value = true
        }
    }

    fun refreshPasswordStatus() {
        viewModelScope.launch { refreshPasswordStatusInternal() }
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
            _isLoading.value = true
            _authError.value = null
            _authNotice.value = null

            authRepository.signIn(email, password)
                .onSuccess {
                    if (activateCurrentSession(rememberMe)) {
                        _hasPassword.value = true
                        onSuccess()
                    }
                }
                .onFailure { error ->
                    _authError.value = when (error) {
                        is AuthFailure.InvalidCredentials  -> MSG_INVALID_CREDENTIALS
                        is AuthFailure.EmailNotConfirmed   -> MSG_EMAIL_NOT_CONFIRMED
                        is AuthFailure.RateLimited         -> MSG_RATE_LIMITED
                        is AuthFailure.NetworkUnavailable  -> MSG_NETWORK
                        else                               -> MSG_SIGN_IN_FALLBACK
                    }
                }

            _isLoading.value = false
        }
    }

    fun signUp(
        email: String,
        password: String,
        rememberMe: Boolean = false,
        onOtpSent: () -> Unit
    ) {
        viewModelScope.launch {
            _isLoading.value = true
            _authError.value = null
            _authNotice.value = null

            authRepository.signUp(email, password)
                .onSuccess {
                    // Note: a successful sign-up is ambiguous. Supabase answers an
                    // unconfirmed duplicate with fake success and re-sends the
                    // confirmation email, so this screen is also shown when the
                    // address already has an account awaiting verification. That
                    // is unavoidable without disclosing account existence, and
                    // OtpVerifyForm's unconditional sign-in hint points those
                    // users at the login screen.
                    _pendingEmailForOtp.value = email
                    _pendingRememberMe.value = rememberMe
                    _emailAuthStep.value = EmailAuthStep.RegistrationOtp
                    startResendCooldown()
                    onOtpSent()
                }
                .onFailure { error ->
                    _authError.value = when (error) {
                        is AuthFailure.RateLimited        -> MSG_RATE_LIMITED
                        is AuthFailure.NetworkUnavailable -> MSG_NETWORK
                        is AuthFailure.WeakPassword       -> MSG_WEAK_PASSWORD
                        is AuthFailure.EmailAlreadyRegistered ->
                            MSG_EMAIL_ALREADY_REGISTERED
                        else                              -> MSG_SIGN_UP_FALLBACK
                    }
                }

            _isLoading.value = false
        }
    }

    fun verifyRegistrationOtp(
        otp: String,
        onSuccess: () -> Unit
    ) {
        val email = _pendingEmailForOtp.value
        if (email == null) {
            // Reachable after process death: LoginScreen restores the OTP screen from
            // saved state, but this ViewModel's pending signup does not survive.
            _authError.value = MSG_NO_PENDING_REGISTRATION
            return
        }

        viewModelScope.launch {
            _isLoading.value = true
            _authError.value = null
            _authNotice.value = null

            authRepository.verifyOtp(email, otp)
                .onSuccess {
                    if (activateCurrentSession(_pendingRememberMe.value)) {
                        _emailAuthStep.value = EmailAuthStep.Complete
                        _pendingEmailForOtp.value = null
                        _pendingRememberMe.value = false
                        onSuccess()
                    }
                }
                .onFailure { error ->
                    _authError.value = when (error) {
                        is AuthFailure.NetworkUnavailable -> MSG_NETWORK
                        else                             -> MSG_OTP_INVALID
                    }
                }

            _isLoading.value = false
        }
    }

    fun resendRegistrationOtp() {
        val email = _pendingEmailForOtp.value ?: return
        if (_resendSecondsRemaining.value > 0) return

        viewModelScope.launch {
            _isLoading.value = true
            _authError.value = null
            _authNotice.value = null

            authRepository.resendConfirmationEmail(email)
                .onSuccess { startResendCooldown() }
                .onFailure { error ->
                    _authError.value = when (error) {
                        is AuthFailure.RateLimited        -> MSG_OTP_RESEND_RATE_LIMITED
                        is AuthFailure.NetworkUnavailable -> MSG_NETWORK
                        else                              -> MSG_OTP_RESEND_FALLBACK
                    }
                }

            _isLoading.value = false
        }
    }

    fun resetEmailAuth() {
        _emailAuthStep.value = EmailAuthStep.None
        _pendingEmailForOtp.value = null
        _pendingRememberMe.value = false
        _authError.value = null
        _authNotice.value = null
        clearResendCooldown()
    }

    fun resetAuthState() {
        _emailAuthStep.value = EmailAuthStep.None
        _pendingEmailForOtp.value = null
        _pendingRememberMe.value = false
        _pendingLinkingEmail.value = null
        _pendingPasswordResetEmail.value = null
        _authError.value = null
        _authNotice.value = null
        clearResendCooldown()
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
        _authNotice.value = null

    }

    fun signInWithGoogle(
        activity: Activity,
        rememberMe: Boolean = true,
        onSuccess: (displayName: String?, avatarUrl: String?) -> Unit
    ) {
        viewModelScope.launch {
            _isLoading.value = true
            _authError.value = null
            _authNotice.value = null

            authRepository.signInWithGoogle(activity)
                .onSuccess { profile ->
                    if (activateCurrentSession(rememberMe)) {
                        refreshPasswordStatusInternal()
                        onSuccess(profile.displayName, profile.avatarUrl)
                    }
                }
                .onFailure { error ->
                    _pendingLinkingEmail.value = null
                    _authError.value = when (error) {
                        is AuthFailure.Cancelled          -> null
                        is AuthFailure.NetworkUnavailable -> MSG_NETWORK
                        else                             -> MSG_GOOGLE_FALLBACK
                    }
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
            _authNotice.value = null

            authRepository.signIn(email, password)
                .onSuccess {
                    authRepository.linkGoogleIdentity()
                        .onSuccess {
                            if (activateCurrentSession(rememberMe = false)) {
                                _pendingLinkingEmail.value = null
                                _authNotice.value = MSG_LINK_SUCCESS
                                onComplete(true, null)
                            } else {
                                onComplete(false, MSG_SESSION_PERSISTENCE)
                            }
                        }
                        .onFailure { error ->
                            val message = when (error) {
                                is AuthFailure.NetworkUnavailable -> MSG_NETWORK
                                else                             -> MSG_LINK_FALLBACK
                            }
                            _authError.value = message
                            onComplete(false, message)
                        }
                }
                .onFailure { error ->
                    val message = when (error) {
                        is AuthFailure.InvalidCredentials -> MSG_LINK_WRONG_PASSWORD
                        is AuthFailure.NetworkUnavailable -> MSG_NETWORK
                        else                             -> MSG_LINK_WRONG_PASSWORD
                    }
                    _authError.value = message
                    onComplete(false, message)
                }

            _isLoading.value = false
        }
    }

    fun cancelAccountLinking() {
        _pendingLinkingEmail.value = null
        _authError.value = null
        _authNotice.value = null

    }

    fun addPasswordToGoogleAccount(
        currentPassword: String? = null,
        newPassword: String,
        onComplete: (Boolean, String?) -> Unit
    ) {
        viewModelScope.launch {
            _isLoading.value = true
            _authError.value = null
            _authNotice.value = null

            if (currentPassword != null) {
                val userEmail = authRepository.getCurrentUser()?.email
                if (userEmail.isNullOrBlank()) {
                    _isLoading.value = false
                    onComplete(false, "No authenticated user")
                    return@launch
                }

                authRepository.signIn(userEmail, currentPassword)
                    .onFailure { error ->
                        _isLoading.value = false
                        val message = when (error) {
                            is AuthFailure.InvalidCredentials -> MSG_CURRENT_PASSWORD_WRONG
                            is AuthFailure.NetworkUnavailable -> MSG_NETWORK
                            else                             -> MSG_CURRENT_PASSWORD_WRONG
                        }
                        onComplete(false, message)
                        return@launch
                    }
            }

            authRepository.updatePasswordWithMetadata(newPassword)
                .onSuccess {
                    _hasPassword.value = true
                    _authNotice.value =
                        if (currentPassword != null) MSG_PASSWORD_CHANGED
                        else MSG_PASSWORD_ADDED
                    onComplete(true, null)
                }
                .onFailure { error ->
                    val message = when (error) {
                        is AuthFailure.NetworkUnavailable -> MSG_NETWORK
                        is AuthFailure.WeakPassword       -> MSG_WEAK_PASSWORD
                        else                             -> MSG_PASSWORD_CHANGE_FALLBACK
                    }
                    _authError.value = message
                    onComplete(false, message)
                }

            _isLoading.value = false
        }
    }

    fun sendPasswordResetEmail(
        email: String,
        onSuccess: () -> Unit
    ) {
        if (_resendSecondsRemaining.value > 0) return

        viewModelScope.launch {
            _isLoading.value = true
            _authError.value = null
            _authNotice.value = null

            val normalizedEmail = email.trim()

            authRepository.sendPasswordResetEmail(normalizedEmail)
                .onFailure { error ->
                    // Only network failures are safe to surface here.
                    // Rate-limit and all other failures still show the
                    // non-revealing message so we don't leak whether an
                    // account exists for this email.
                    if (error is AuthFailure.NetworkUnavailable) {
                        _authError.value = MSG_NETWORK
                        _isLoading.value = false
                        return@launch
                    }
                }

            _pendingPasswordResetEmail.value = normalizedEmail
            _authNotice.value = MSG_PASSWORD_RESET_SENT
            startResendCooldown()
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
            _authError.value = MSG_NO_PENDING_RESET
            return
        }

        viewModelScope.launch {
            _isLoading.value = true
            _authError.value = null
            _authNotice.value = null

            authRepository.verifyPasswordResetOtp(email, otp)
                .onSuccess { onSuccess() }
                .onFailure { error ->
                    _authError.value = when (error) {
                        is AuthFailure.InvalidOrExpiredOtp -> MSG_OTP_INVALID
                        is AuthFailure.NetworkUnavailable  -> MSG_NETWORK
                        else                               -> MSG_RESET_OTP_FALLBACK
                    }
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
            _authNotice.value = null

            authRepository.updatePasswordAfterReset(newPassword)
                .onSuccess {
                    _pendingPasswordResetEmail.value = null
                    _isLoggedIn.value = false
                    _hasPassword.value = false
                    onSuccess()
                }
                .onFailure { error ->
                    _authError.value = when (error) {
                        is AuthFailure.NetworkUnavailable -> MSG_NETWORK
                        is AuthFailure.WeakPassword       -> MSG_WEAK_PASSWORD
                        else                             -> MSG_UPDATE_PASSWORD_FALLBACK
                    }
                }

            _isLoading.value = false
        }
    }

    fun cancelPasswordReset() {
        _pendingPasswordResetEmail.value = null
        _authError.value = null
        _authNotice.value = null
        clearResendCooldown()
    }

    // ── Private helpers ───────────────────────────────────────────────────────

    private suspend fun activateCurrentSession(rememberMe: Boolean): Boolean {
        val persistenceResult = authRepository.setSessionPersistence(rememberMe)

        if (persistenceResult.isSuccess) {
            _isLoggedIn.value = true
            return true
        }

        authRepository.signOut()
        _isLoggedIn.value = false
        _hasPassword.value = false
        _authError.value = MSG_SESSION_PERSISTENCE
        return false
    }

    private fun refreshPasswordStatusInternal() {
        _hasPassword.value =
            authRepository.getHasPasswordFromMetadata() || authRepository.hasPassword()
    }
}
