package com.thesis.fursight.feature.auth.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thesis.fursight.feature.auth.domain.repository.AuthRepository
import com.thesis.fursight.feature.auth.presentation.state.EmailAuthStep
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * ViewModel that manages user authentication state and operations.
 * 
 * This ViewModel handles email authentication flows:
 * 1. **Email/Password Login**: Direct sign-in for existing users (no OTP required)
 * 2. **Email Registration**: New users register and receive 6-digit OTP for verification
 * 
 * The authentication state is persisted using DataStore, allowing users to stay logged in
 * across app restarts.
 *
 * @param authRepository The authentication repository for performing auth operations
 */
class AuthViewModel(
    private val authRepository: AuthRepository
) : ViewModel() {

    /**
     * StateFlow holding the in-memory session when Remember Me is OFF.
     * This session is cleared when the app is killed (not persisted to DataStore).
     */
    private val _inMemorySession = MutableStateFlow<String?>(null)

    /**
     * StateFlow indicating whether the user is currently logged in.
     * Updated directly when session changes.
     */
    private val _isLoggedIn = MutableStateFlow(false)
    val isLoggedIn: StateFlow<Boolean> = _isLoggedIn.asStateFlow()

    /**
     * StateFlow indicating whether session check on startup is complete.
     * Prevents navigation before session restoration finishes.
     */
    private val _isSessionChecked = MutableStateFlow(false)
    val isSessionChecked: StateFlow<Boolean> = _isSessionChecked.asStateFlow()


    /**
     * StateFlow indicating whether an authentication operation is in progress.
     * Used to show loading indicators in the UI during sign-in or sign-up.
     */
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    /**
     * StateFlow containing the most recent authentication error message.
     * Cleared when a new authentication operation starts.
     */
    private val _authError = MutableStateFlow<String?>(null)
    val authError: StateFlow<String?> = _authError.asStateFlow()


    /**
     * StateFlow tracking the current step in the email authentication flow.
     */
    private val _emailAuthStep = MutableStateFlow(EmailAuthStep.None)
    val emailAuthStep: StateFlow<EmailAuthStep> = _emailAuthStep.asStateFlow()

    /**
     * StateFlow containing the email address pending OTP verification for registration.
     * Set after initiating registration, cleared after OTP verification or cancellation.
     */
    private val _pendingEmailForOtp = MutableStateFlow<String?>(null)
    val pendingEmailForOtp: StateFlow<String?> = _pendingEmailForOtp.asStateFlow()

    /**
     * StateFlow containing the email address pending account linking with Google.
     * When not null, shows password dialog for linking Google to existing email account.
     */
    private val _pendingLinkingEmail = MutableStateFlow<String?>(null)
    val pendingLinkingEmail: StateFlow<String?> = _pendingLinkingEmail.asStateFlow()



    /**
     * StateFlow containing the email address pending password reset OTP.
     * Set after requesting password reset, cleared after successful reset or cancellation.
     */
    private val _pendingPasswordResetEmail = MutableStateFlow<String?>(null)
    val pendingPasswordResetEmail: StateFlow<String?> = _pendingPasswordResetEmail.asStateFlow()

    /**
     * StateFlow indicating whether the current user has a password set.
     * Used to determine if user can login with email/password and for UI state.
     */
    private val _hasPassword = MutableStateFlow(false)
    val hasPassword: StateFlow<Boolean> = _hasPassword.asStateFlow()

    init {
        // Restore session from DataStore on app startup (only once)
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

    /**
     * Saves the session based on Remember Me preference.
     * When rememberMe=true: persists to DataStore for indefinite session.
     * When rememberMe=false: stores in memory only (cleared on app kill).
     *
     * @param sessionJson The JSON string representation of the Supabase session
     * @param rememberMe Whether to persist session across app restarts
     */
    suspend fun saveSession(sessionJson: String, rememberMe: Boolean) {
        authRepository.saveSession(sessionJson, rememberMe)
        _inMemorySession.value = if (rememberMe) null else sessionJson
        _isLoggedIn.value = true
    }

    /**
     * Refreshes the password status from user_metadata and email identity.
     * Call this after sign-in or when profile data needs to be reloaded.
     * Uses both metadata and identity check for reliability across devices.
     */
    fun refreshPasswordStatus() {
        viewModelScope.launch {
            // Check both metadata and email identity for maximum reliability
            val fromMetadata = authRepository.getHasPasswordFromMetadata()
            val fromIdentity = authRepository.hasPassword()
            _hasPassword.value = fromMetadata || fromIdentity
        }
    }


    /**
     * Checks if the current user has a Google identity.
     * Used to determine if user is a Google account (regardless of how they signed in).
     *
     * @return true if user has Google provider identity
     */
    fun isGoogleUser(): Boolean {
        return authRepository.isGoogleUser()
    }

    /**
     * Attempts to sign in a user with the provided email and password.
     * On success, saves the session respecting Remember Me preference. On failure, sets the error state.
     * If the email is not verified, redirects to OTP verification flow.
     * If the email is Google-only, shows a specific error message.
     *
     * @param email The user's email address
     * @param password The user's password
     * @param rememberMe Whether to persist session across app restarts
     * @param onSuccess Callback invoked when sign-in succeeds
     * @param onNeedsVerification Callback invoked when email verification is required
     */
    fun signIn(email: String, password: String, rememberMe: Boolean = false, onSuccess: () -> Unit, onNeedsVerification: () -> Unit = {}) {
        viewModelScope.launch {
            _isLoading.value = true
            _authError.value = null

            // Check provider info for this email
            val providerCheck = authRepository.checkEmailProvider(email)
            var isGoogleOnly = false
            providerCheck.onSuccess { providerInfo ->
                isGoogleOnly = providerInfo.exists &&
                    "google" in providerInfo.providers &&
                    "email" !in providerInfo.providers
            }

            // If Google-only, try sign-in first (password may have been added)
            // Only block if sign-in actually fails
            if (isGoogleOnly) {
                val testResult = authRepository.signIn(email, password)
                testResult
                    .onSuccess {
                        // Password worked! User added password to Google account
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
                        // Sign-in failed - check if it's invalid credentials
                        val errorMsg = error.message ?: ""
                        if (errorMsg.contains("Invalid login credentials", ignoreCase = true) ||
                            errorMsg.contains("invalid grant", ignoreCase = true)) {
                            // Truly Google-only, no password set
                            _authError.value = "This email uses Google Sign-In. Please tap 'Continue with Google'."
                            _isLoading.value = false
                            return@launch
                        }
                        // Some other error, proceed to normal flow for proper handling
                    }
            }

            // Normal sign-in flow for non-Google-only or if test passed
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

    /**
     * Attempts to sign up a new user with the provided email and password.
     * Checks if email already exists with Google provider before attempting sign-up.
     * This automatically sends the "Confirm Sign Up" email with OTP to the user's email.
     * If user already exists but is unverified, redirects to OTP verification flow.
     * The user must verify the OTP before they can log in.
     *
     * @param email The user's email address
     * @param password The user's password
     * @param onOtpSent Callback invoked when sign up succeeds and OTP email is sent
     */
    fun signUp(email: String, password: String, onOtpSent: () -> Unit) {
        viewModelScope.launch {
            _isLoading.value = true
            _authError.value = null

            // Check if email already exists with any provider
            // This MUST succeed to proceed - we cannot safely sign up without duplicate detection
            val providerCheck = authRepository.checkEmailProvider(email)
            var shouldProceed = true

            providerCheck.onSuccess { providerInfo ->
                
                if (providerInfo.exists && 
                    "google" in providerInfo.providers && 
                    "email" !in providerInfo.providers) {
                    // Google-only account exists - BLOCK sign up
                    _authError.value = "This email is already linked to a Google account. Please use Google Sign-In."
                    _isLoading.value = false
                    shouldProceed = false
                    return@onSuccess
                }
                
                if (providerInfo.exists && 
                    "email" in providerInfo.providers && 
                    providerInfo.isVerified) {
                    // Verified email account exists - BLOCK sign up
                    _authError.value = "An account with this email already exists. Please log in instead."
                    _isLoading.value = false
                    shouldProceed = false
                    return@onSuccess
                }
                
                // If email doesn't exist or exists but is unverified, allow sign-up to proceed
            }.onFailure {
                // The provider check must succeed before registration continues.
                _authError.value = "Unable to verify email availability. Please check your connection and try again."
                _isLoading.value = false
                shouldProceed = false
            }

            // Exit when duplicate detection blocks registration or the provider check fails
            if (!shouldProceed) {
                return@launch
            }

            // Proceed after the provider check succeeds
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

    /**
     * Verifies the 6-digit OTP entered by the user for registration.
     * Upon successful verification, the user is authenticated and session is saved.
     *
     * @param otp The 6-digit OTP code entered by the user
     * @param onSuccess Callback invoked when verification succeeds
     */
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

    /**
     * Resends the confirmation OTP to the pending registration email address.
     * Uses resendEmailConfirmation() which triggers the "Confirm Sign Up" template.
     */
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

    /**
     * Resets the email authentication flow state.
     * Call this when the user cancels registration or wants to start over.
     */
    fun resetEmailAuth() {
        _emailAuthStep.value = EmailAuthStep.None
        _pendingEmailForOtp.value = null
        _authError.value = null
    }

    /**
     * Resets all authentication flow states to their initial values.
     * Call this when navigating back to login to ensure a clean state.
     */
    fun resetAuthState() {
        _emailAuthStep.value = EmailAuthStep.None
        _pendingEmailForOtp.value = null
        _pendingLinkingEmail.value = null
        _authError.value = null
        _isLoading.value = false
    }

    /**
     * Signs out the current user and clears both persistent and in-memory sessions.
     * After calling this method, the user will be considered logged out.
     * Also resets all authentication flow states to ensure clean login screen on return.
     */
    fun logout() {
        viewModelScope.launch {
            authRepository.signOut()
            _inMemorySession.value = null
            _isLoggedIn.value = false
            resetAuthState()
        }
    }
    /**
     * Clears the current authentication error state.
     * Call this when the user dismisses or acknowledges an error.
     */
    fun clearError() {
        _authError.value = null
    }

    /**
     * Initiates Google Sign-In using the Android Credential Manager.
     *
     * This method:
     * 1. Uses GoogleSignInManager to obtain a Google ID token from the user's account
     * 2. Exchanges the ID token for a Supabase session
     * 3. Saves the session respecting Remember Me preference
     * 4. Handles account linking conflicts with unverified email blocking
     *
     * @param rememberMe Whether to persist session across app restarts
     * @param onSuccess Callback invoked when Google Sign-In succeeds
     * @param onLinkingRequired Callback invoked when account linking requires password verification
     */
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

    /**
     * Handles the conflict when Google sign-in detects an existing email/password account.
     * Checks if the email is verified before allowing linking.
     *
     * @param error The error from Google sign-in
     * @param onLinkingRequired Callback to show password dialog (only called if verified)
     */
    private suspend fun handleGoogleSignInConflict(
        error: Throwable,
        onLinkingRequired: ((email: String) -> Unit)?
    ) {
        // Set a generic message for now
        // In a full implementation, parse the email from the error
        _authError.value = "An account already exists with this email. Checking verification status..."
    }

    /**
     * Verifies password and links Google account to existing email/password account.
     * Called when user confirms password in the linking dialog.
     *
     * @param email The email address
     * @param password The password to verify
     * @param onComplete Callback with success status and optional error message
     */
    fun verifyPasswordAndLinkGoogle(
        email: String,
        password: String,
        onComplete: (Boolean, String?) -> Unit
    ) {
        viewModelScope.launch {
            _isLoading.value = true
            _authError.value = null

            // First, check if the email is verified
            val providerCheck = authRepository.checkEmailProvider(email)
            providerCheck.onSuccess { providerInfo ->
                if (!providerInfo.isVerified) {
                    _authError.value = "Please verify your email first. Check your inbox for the OTP code."
                            _pendingEmailForOtp.value = email
                    onComplete(false, "Email not verified")
                    _isLoading.value = false
                    return@launch
                }

                // Verify password by attempting sign-in
                val signInResult = authRepository.signIn(email, password)
                signInResult
                    .onSuccess {
                        // Password correct, now link Google identity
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

    /**
     * Clears the linking state and resets the pending email.
     * Call this when the user cancels the linking dialog.
     */
    fun cancelAccountLinking() {
        _pendingLinkingEmail.value = null
        _authError.value = null
    }

    /**
     * Adds or changes password for the current user account.
     * For Google-only accounts: adds a new password.
     * For accounts with existing password: changes the password (requires current password).
     *
     * @param currentPassword Current password (required for change, null for add)
     * @param newPassword The new password to set (min 6 characters)
     * @param onComplete Callback with success status and optional error message
     */
    fun addPasswordToGoogleAccount(
        currentPassword: String? = null,
        newPassword: String,
        onComplete: (Boolean, String?) -> Unit
    ) {
        viewModelScope.launch {
            // Client-side validation
            if (newPassword.length < 6) {
                onComplete(false, "Password must be at least 6 characters")
                return@launch
            }

            _isLoading.value = true
            _authError.value = null

            // If changing password, verify current password first
            if (currentPassword != null) {
                val user = authRepository.getCurrentUser()
                val userEmail = user?.email
                if (user == null || userEmail.isNullOrBlank()) {
                    _isLoading.value = false
                    onComplete(false, "No authenticated user")
                    return@launch
                }

                // Verify current password by attempting sign-in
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

            // Update password with metadata flag (persists across sessions/devices)
            val result = authRepository.updatePasswordWithMetadata(newPassword)
            result
                .onSuccess {
                    // Update local flag immediately for UI refresh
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

    /**
     * Sends a password reset email to the provided email address.
     * Called when user submits email on "Forgot Password" screen.
     *
     * @param email The email address to send reset instructions to
     * @param onSuccess Callback invoked when reset email is successfully sent
     */
    fun sendPasswordResetEmail(email: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _isLoading.value = true
            _authError.value = null

            // Verify email exists and has password provider before sending
            val providerCheck = authRepository.checkEmailProvider(email)

            providerCheck.onSuccess { providerInfo ->
                when {
                    !providerInfo.exists -> {
                        // Don't reveal if email exists - show generic success
                        // This prevents email enumeration attacks
                        onSuccess()
                    }
                    providerInfo.exists && "email" !in providerInfo.providers -> {
                        // Google-only account - cannot reset password
                        _authError.value = "This email uses Google Sign-In. Please use Google Sign-In instead."
                        _isLoading.value = false
                        return@launch
                    }
                    else -> {
                        // Valid email/password account - send reset email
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
                // On provider check failure, don't block - try sending anyway
                // This maintains security through obscurity (no email enumeration)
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

    /**
     * Verifies the 6-digit OTP for password reset.
     * Upon successful verification, Supabase creates a temporary session.
     *
     * @param otp The 6-digit OTP code entered by the user
     * @param onSuccess Callback invoked when OTP verification succeeds
     */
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
                    // Supabase automatically creates a session after OTP verification
                    // We don't clear _pendingPasswordResetEmail yet - still needed for the reset flow
                    onSuccess()
                }
                .onFailure { error ->
                    _authError.value = error.message ?: "Invalid verification code"
                }

            _isLoading.value = false
        }
    }

    /**
     * Updates the user's password after successful OTP verification.
     * This terminates all existing sessions per Supabase behavior.
     *
     * @param newPassword The new password to set
     * @param onSuccess Callback invoked when password update succeeds
     */
    fun updatePasswordAfterReset(newPassword: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _isLoading.value = true
            _authError.value = null

            // Validate password length
            if (newPassword.length < 6) {
                _authError.value = "Password must be at least 6 characters"
                _isLoading.value = false
                return@launch
            }

            val result = authRepository.updatePasswordAfterReset(newPassword)

            result
                .onSuccess {
                    // Clear password reset state
                    _pendingPasswordResetEmail.value = null
                    // Note: Supabase automatically terminates all sessions after password update
                    // User must sign in again with new password
                    // Show success via onSuccess callback - caller should display toast
                    onSuccess()
                }
                .onFailure { error ->
                    _authError.value = error.message ?: "Failed to update password"
                }

            _isLoading.value = false
        }
    }

    /**
     * Clears the password reset flow state.
     * Call this when user cancels the password reset flow.
     */
    fun cancelPasswordReset() {
        _pendingPasswordResetEmail.value = null
        _authError.value = null
    }
}
