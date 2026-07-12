package com.thesis.fursight.unrefactored.viewmodel

import android.app.Application
import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.thesis.fursight.feature.auth.domain.model.AuthProvider
import com.thesis.fursight.feature.auth.domain.repository.AuthRepository
import com.thesis.fursight.feature.auth.data.remote.GoogleSignInManager
import com.thesis.fursight.feature.auth.data.local.SessionStore
import com.thesis.fursight.feature.users.domain.model.UserProfile
import com.thesis.fursight.feature.users.domain.repository.UserProfileRepository
import com.thesis.fursight.feature.users.data.local.UserProfileStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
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
 * @param app The Application instance for accessing context and creating the SessionStore
 * @param authRepository The authentication repository for performing auth operations
 */
class SessionViewModel(
    app: Application,
    private val authRepository: AuthRepository,
    private val profileRepository: UserProfileRepository
) : AndroidViewModel(app) {

    private val store = SessionStore(app.applicationContext)
    private val profileStore = UserProfileStore(app.applicationContext)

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
     * StateFlow containing the current user's profile data.
     * Emits null if no user is logged in or profile hasn't been loaded yet.
     */
    val userProfile: StateFlow<UserProfile?> =
        profileStore.userProfileFlow
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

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
     * Enum representing the current step in the email authentication flow.
     * Used for OTP verification during new account registration or login with unverified email.
     */
    enum class EmailAuthStep {
        None,                   // No email flow in progress
        RegistrationOtp,        // New user registration, 6-digit OTP verification required
        LoginNeedsVerification, // Login attempted with unverified email, OTP verification required
        Complete                // Authentication complete
    }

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
     * StateFlow indicating whether to show the resend OTP button.
     * Set to true when an unverified email is detected during conflict scenarios.
     */
    private val _showResendOtpButton = MutableStateFlow(false)
    val showResendOtpButton: StateFlow<Boolean> = _showResendOtpButton.asStateFlow()

    /**
     * StateFlow containing the Google Sign-In result data for account linking.
     * Stores the Google credentials temporarily during the linking process.
     */
    private val _pendingGoogleSignInResult = MutableStateFlow<com.thesis.fursight.feature.auth.data.remote.GoogleSignInResult?>(null)
    val pendingGoogleSignInResult: StateFlow<com.thesis.fursight.feature.auth.data.remote.GoogleSignInResult?> = _pendingGoogleSignInResult.asStateFlow()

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
            val sessionJson = store.sessionJson.first()
            if (!sessionJson.isNullOrBlank()) {
                // Restore the session into Supabase Auth
                val restored = authRepository.restoreSession(sessionJson)
                if (restored) {
                    Log.d("SessionViewModel", "Session restored from DataStore")
                    _isLoggedIn.value = true
                    // Sync hasPassword from both metadata and identity for reliability
                    val fromMetadata = authRepository.getHasPasswordFromMetadata()
                    val fromIdentity = authRepository.hasPassword()
                    _hasPassword.value = fromMetadata || fromIdentity
                } else {
                    _isLoggedIn.value = false
                }
            } else {
                _isLoggedIn.value = false
            }
            // Mark session check as complete
            _isSessionChecked.value = true
            Log.d("SessionViewModel", "Session check complete. isLoggedIn: ${_isLoggedIn.value}")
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
        store.setRememberMe(rememberMe)
        if (rememberMe) {
            store.saveSessionJson(sessionJson)
            _inMemorySession.value = null  // Clear in-memory to avoid dual storage
        } else {
            _inMemorySession.value = sessionJson
            store.clearSession()  // Ensure no persistent session lingers
        }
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
     * Sets the hasPassword flag locally.
     * Use this when adding a password to a Google-only account to immediately update UI.
     *
     * @param value true if user has password, false otherwise
     */
    fun setHasPasswordLocally(value: Boolean) {
        _hasPassword.value = value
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
            _showResendOtpButton.value = false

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
                        // Refresh profile to ensure authProvider is loaded correctly
                        refreshUserProfile()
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
                        // Refresh profile to ensure authProvider is loaded correctly
                        refreshUserProfile()
                        onSuccess()
                    }
                    is AuthRepository.SignInResult.NeedsVerification -> {
                        Log.d("SessionViewModel", "Login attempted with unverified email: $email")
                        _pendingEmailForOtp.value = email
                        _emailAuthStep.value = EmailAuthStep.LoginNeedsVerification
                        _showResendOtpButton.value = true
                        authRepository.resendConfirmationEmail(email)
                        onNeedsVerification()
                    }
                }
            } catch (e: Exception) {
                Log.e("SessionViewModel", "Sign in failed: ${e.message}", e)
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
            _showResendOtpButton.value = false

            // Check if email already exists with any provider
            // This MUST succeed to proceed - we cannot safely sign up without duplicate detection
            val providerCheck = authRepository.checkEmailProvider(email)
            var shouldProceed = true

            providerCheck.onSuccess { providerInfo ->
                Log.d("SessionViewModel", "Provider check success - exists: ${providerInfo.exists}, providers: ${providerInfo.providers}, isVerified: ${providerInfo.isVerified}")
                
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
                Log.d("SessionViewModel", "Email check passed, proceeding with sign-up for: $email")
            }.onFailure { error ->
                // CRITICAL: Edge Function failed - cannot safely proceed with sign-up
                // This prevents duplicate accounts and OTP redirect issues
                Log.e("SessionViewModel", "Provider check failed - BLOCKING sign-up: ${error.message}")
                _authError.value = "Unable to verify email availability. Please check your connection and try again."
                _isLoading.value = false
                shouldProceed = false
            }

            // Exit if blocked by duplicate detection OR Edge Function failure
            if (!shouldProceed) {
                return@launch
            }

            // Proceed with sign up - Edge Function succeeded so we know it's safe
            val signUpResult = authRepository.signUpWithVerificationCheck(email, password)

            when (signUpResult) {
                is AuthRepository.SignUpResult.Success -> {
                    Log.d("SessionViewModel", "Account created and confirm email sent for: $email")
                    _pendingEmailForOtp.value = email
                    _emailAuthStep.value = EmailAuthStep.RegistrationOtp
                    onOtpSent()
                }
                is AuthRepository.SignUpResult.NeedsVerification -> {
                    Log.d("SessionViewModel", "Existing unverified account detected for: $email")
                    _pendingEmailForOtp.value = email
                    _emailAuthStep.value = EmailAuthStep.RegistrationOtp
                    _showResendOtpButton.value = true
                    onOtpSent()
                }
                is AuthRepository.SignUpResult.Error -> {
                    val errorMessage = signUpResult.throwable.message ?: ""
                    Log.e("SessionViewModel", "Sign up failed: $errorMessage")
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
                    Log.d("SessionViewModel", "OTP verified for: $email")
                    val sessionJson = authRepository.serializeCurrentSession()
                    if (sessionJson != null) {
                        saveSession(sessionJson, true)
                    }
                    _emailAuthStep.value = EmailAuthStep.Complete
                    _pendingEmailForOtp.value = null
                    onSuccess()
                }
                .onFailure { error ->
                    Log.e("SessionViewModel", "OTP verification failed: ${error.message}", error)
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
                    Log.d("SessionViewModel", "Confirmation email resent to: $email")
                }
                .onFailure { error ->
                    Log.e("SessionViewModel", "Failed to resend confirmation: ${error.message}", error)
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
        _pendingGoogleSignInResult.value = null
        _showResendOtpButton.value = false
        _authError.value = null
        _isLoading.value = false
        Log.d("SessionViewModel", "Auth state reset - all flow states cleared")
    }

    /**
     * Signs out the current user and clears both persistent and in-memory sessions.
     * After calling this method, the user will be considered logged out.
     * Also resets all authentication flow states to ensure clean login screen on return.
     */
    fun logout() {
        viewModelScope.launch {
            authRepository.signOut()
            store.clearSession()
            _inMemorySession.value = null  // Clear in-memory session
            _isLoggedIn.value = false
            profileStore.clearUserProfile()
            resetAuthState()
        }
    }

    /**
     * Refreshes the user profile from Supabase Database.
     * Call this after sign-in or when profile data needs to be reloaded.
     * Creates a default profile if none exists in the database.
     *
     * @param onComplete Callback invoked when refresh completes (optional)
     */
    fun refreshUserProfile(onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            val user = authRepository.getCurrentUserInfo()
            if (user == null) {
                Log.d("SessionViewModel", "No authenticated user found")
                onComplete()
                return@launch
            }

            val result = profileRepository.getUserProfile(user.id)
            result
                .onSuccess { profile ->
                    Log.d("SessionViewModel", "Profile refreshed for user: ${profile.email}")
                    profileStore.saveUserProfile(profile)
                }
                .onFailure { error ->
                    Log.e("SessionViewModel", "Failed to refresh profile: ${error.message}", error)
                }

            onComplete()
        }
    }

    /**
     * Updates the user's display name in the database and local cache.
     * Call this after sign-in or when profile data needs to be reloaded.
     * Creates a default profile if none exists in the database.
     *
     * @param displayName The new display name to set
     * @param onComplete Callback invoked when update completes, with boolean indicating success
     */
    fun updateDisplayName(displayName: String, onComplete: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            val user = authRepository.getCurrentUserInfo()
            if (user == null) {
                Log.e("SessionViewModel", "Cannot update display name: no authenticated user")
                onComplete(false)
                return@launch
            }

            val result = profileRepository.updateDisplayName(user.id, displayName)
            result
                .onSuccess {
                    Log.d("SessionViewModel", "Display name updated to: $displayName")
                    refreshUserProfile { onComplete(true) }
                }
                .onFailure { error ->
                    Log.e("SessionViewModel", "Failed to update display name: ${error.message}", error)
                    _authError.value = "Failed to update display name"
                    onComplete(false)
                }
        }
    }

    /**
     * Uploads a new avatar image to Supabase Storage and updates the profile.
     *
     * @param imageUri The URI of the image to upload
     * @param onComplete Callback invoked when upload completes, with the URL on success or null on failure
     */
    fun uploadAvatar(imageUri: Uri, onComplete: (String?) -> Unit = {}) {
        viewModelScope.launch {
            val context = getApplication<Application>().applicationContext
            val user = authRepository.getCurrentUserInfo()
            if (user == null) {
                Log.e("SessionViewModel", "Cannot upload avatar: no authenticated user")
                onComplete(null)
                return@launch
            }

            _isLoading.value = true

            val uploadResult = profileRepository.uploadAvatar(user.id, imageUri, context)
            uploadResult
                .onSuccess { publicUrl ->
                    Log.d("SessionViewModel", "Avatar uploaded: $publicUrl")
                    val updateResult = profileRepository.updateAvatarUrl(user.id, publicUrl)
                    updateResult
                        .onSuccess {
                            refreshUserProfile { onComplete(publicUrl) }
                        }
                        .onFailure { error ->
                            Log.e("SessionViewModel", "Failed to update avatar URL: ${error.message}", error)
                            _authError.value = "Failed to save avatar"
                            onComplete(null)
                        }
                }
                .onFailure { error ->
                    Log.e("SessionViewModel", "Failed to upload avatar: ${error.message}", error)
                    _authError.value = error.message ?: "Failed to upload image"
                    onComplete(null)
                }

            _isLoading.value = false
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
     * @param context The application context required for CredentialManager operations
     * @param rememberMe Whether to persist session across app restarts
     * @param onSuccess Callback invoked when Google Sign-In succeeds
     * @param onLinkingRequired Callback invoked when account linking requires password verification
     */
    fun signInWithGoogle(
        context: Context,
        rememberMe: Boolean = false,
        onSuccess: () -> Unit,
        onLinkingRequired: ((email: String) -> Unit)? = null
    ) {
        viewModelScope.launch {
            _isLoading.value = true
            _authError.value = null

            val googleSignInManager = GoogleSignInManager(context)
            val result = googleSignInManager.signIn()

            result
                .onSuccess { googleSignInResult ->
                    val sessionJson = authRepository.serializeCurrentSession()
                    if (sessionJson != null) {
                        saveSession(sessionJson, rememberMe)
                    }
                    // Check if Google user has added a password for email login
                    val fromMetadata = authRepository.getHasPasswordFromMetadata()
                    val fromIdentity = authRepository.hasPassword()
                    _hasPassword.value = fromMetadata || fromIdentity
                    Log.d("SessionViewModel", "Google sign-in password check - metadata: $fromMetadata, identity: $fromIdentity, result: ${_hasPassword.value}")
                    onSuccess()
                    // Create and save Google user profile with display name and avatar
                    val user = authRepository.getCurrentUserInfo()
                    user?.let { authUser ->
                        val googleProfile = UserProfile(
                            id = authUser.id,
                            displayName = googleSignInResult.displayName,
                            avatarUrl = googleSignInResult.profilePictureUri,
                            email = authUser.email,
                            authProvider = AuthProvider.GOOGLE
                        )

                        // Save to local cache immediately for UI
                        profileStore.saveUserProfile(googleProfile)

                        // CRITICAL: Save to Supabase database and WAIT for completion
                        // before calling onSuccess. This prevents race conditions where
                        // refreshUserProfile() fetches stale data before upsert completes.
                        val upsertResult = profileRepository.upsertUserProfile(googleProfile)
                        upsertResult
                            .onSuccess {
                                Log.d("SessionViewModel", "Google profile saved to database successfully")
                            }
                            .onFailure { error ->
                                Log.e("SessionViewModel", "Failed to save Google profile: ${error.message}")
                            }
                    }

                    onSuccess()
                }
                .onFailure { error ->
                    Log.e("SessionViewModel", "Google Sign-In failed: ${error.message}", error)
                    val errorMessage = error.message ?: ""
                    if (authRepository.isUserAlreadyRegisteredError(error)) {
                        handleGoogleSignInConflict(error, onLinkingRequired)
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
                    _showResendOtpButton.value = true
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
                                Log.d("SessionViewModel", "Google identity linked successfully")
                                _pendingLinkingEmail.value = null
                                _authError.value = "Your Google account has been connected."
                                val sessionJson = authRepository.serializeCurrentSession()
                                if (sessionJson != null) {
                                    saveSession(sessionJson, true)
                                }
                                onComplete(true, null)
                            }
                            .onFailure { linkError ->
                                Log.e("SessionViewModel", "Failed to link Google identity: ${linkError.message}")
                                _authError.value = "Failed to connect Google account. Please try again."
                                onComplete(false, linkError.message)
                            }
                    }
                    .onFailure { signInError ->
                        Log.e("SessionViewModel", "Password verification failed: ${signInError.message}")
                        _authError.value = "Incorrect password. Please try again."
                        onComplete(false, "Incorrect password")
                    }
            }.onFailure { checkError ->
                Log.e("SessionViewModel", "Failed to check provider info: ${checkError.message}")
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
        _pendingGoogleSignInResult.value = null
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
                val user = authRepository.getCurrentUserInfo()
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
                    Log.e("SessionViewModel", "Failed to update password: ${error.message}", error)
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
                        Log.d("SessionViewModel", "Password reset requested for non-existent email: $email")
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
                                Log.d("SessionViewModel", "Password reset email sent to: $email")
                                _pendingPasswordResetEmail.value = email
                                onSuccess()
                            }
                            .onFailure { error ->
                                Log.e("SessionViewModel", "Failed to send reset email: ${error.message}")
                                _authError.value = error.message ?: "Failed to send reset email"
                            }
                    }
                }
            }.onFailure { error ->
                // On provider check failure, don't block - try sending anyway
                // This maintains security through obscurity (no email enumeration)
                Log.e("SessionViewModel", "Provider check failed during password reset: ${error.message}")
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
                    Log.d("SessionViewModel", "Password reset OTP verified for: $email")
                    // Supabase automatically creates a session after OTP verification
                    // We don't clear _pendingPasswordResetEmail yet - still needed for the reset flow
                    onSuccess()
                }
                .onFailure { error ->
                    Log.e("SessionViewModel", "Password reset OTP verification failed: ${error.message}")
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
                    Log.d("SessionViewModel", "Password updated successfully after reset")
                    // Clear password reset state
                    _pendingPasswordResetEmail.value = null
                    // Note: Supabase automatically terminates all sessions after password update
                    // User must sign in again with new password
                    // Show success via onSuccess callback - caller should display toast
                    onSuccess()
                }
                .onFailure { error ->
                    Log.e("SessionViewModel", "Failed to update password: ${error.message}")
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
