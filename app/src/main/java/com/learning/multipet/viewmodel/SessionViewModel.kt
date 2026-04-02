package com.learning.multipet.viewmodel

import android.app.Application
import android.content.Context
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.learning.multipet.data.AuthRepository
import com.learning.multipet.data.GoogleSignInManager
import com.learning.multipet.data.SessionStore
import com.learning.multipet.data.SignInResult
import com.learning.multipet.data.SignUpResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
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
 */
class SessionViewModel(app: Application) : AndroidViewModel(app) {

    private val store = SessionStore(app.applicationContext)
    private val authRepository = AuthRepository()

    /**
     * StateFlow indicating whether the user is currently logged in.
     * Derived from the stored session JSON - if non-null/non-blank, user is considered logged in.
     */
    val isLoggedIn: StateFlow<Boolean> =
        store.sessionJson
            .map { !it.isNullOrBlank() }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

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
     * Saves the session JSON string to persistent storage.
     * This marks the user as logged in across app restarts.
     *
     * @param sessionJson The JSON string representation of the Supabase session
     */
    fun saveSession(sessionJson: String) {
        viewModelScope.launch { store.saveSessionJson(sessionJson) }
    }

    /**
     * Attempts to sign in a user with the provided email and password.
     * On success, saves the session to DataStore. On failure, sets the error state.
     * If the email is not verified, redirects to OTP verification flow.
     *
     * @param email The user's email address
     * @param password The user's password
     * @param onSuccess Callback invoked when sign-in succeeds
     * @param onNeedsVerification Callback invoked when email verification is required
     */
    fun signIn(email: String, password: String, onSuccess: () -> Unit, onNeedsVerification: () -> Unit = {}) {
        viewModelScope.launch {
            _isLoading.value = true
            _authError.value = null

            try {
                val result = authRepository.signInWithVerificationCheck(email, password)

                when (result) {
                    is SignInResult.Success -> {
                        val sessionJson = authRepository.serializeCurrentSession()
                        sessionJson?.let { saveSession(it) }
                        onSuccess()
                    }
                    is SignInResult.NeedsVerification -> {
                        Log.d("SessionViewModel", "Login attempted with unverified email: $email")
                        _pendingEmailForOtp.value = email
                        _emailAuthStep.value = EmailAuthStep.LoginNeedsVerification
                        // Resend confirmation email for the unverified account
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

            // Use signUpWithVerificationCheck to handle both new and existing unverified accounts
            val signUpResult = authRepository.signUpWithVerificationCheck(email, password)

            when (signUpResult) {
                is SignUpResult.Success -> {
                    Log.d("SessionViewModel", "Account created and confirm email sent for: $email")
                    _pendingEmailForOtp.value = email
                    _emailAuthStep.value = EmailAuthStep.RegistrationOtp
                    onOtpSent()
                }
                is SignUpResult.NeedsVerification -> {
                    Log.d("SessionViewModel", "Existing unverified account detected for: $email")
                    _pendingEmailForOtp.value = email
                    _emailAuthStep.value = EmailAuthStep.RegistrationOtp
                    onOtpSent()
                }
                is SignUpResult.Error -> {
                    Log.e("SessionViewModel", "Sign up failed: ${signUpResult.exception.message}", signUpResult.exception)
                    _authError.value = signUpResult.exception.message ?: "Sign up failed"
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
                    sessionJson?.let { saveSession(it) }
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
     * Signs out the current user and clears the stored session.
     * After calling this method, the user will be considered logged out.
     */
    fun logout() {
        viewModelScope.launch {
            authRepository.signOut()
            store.clearSession()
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
     * 3. Saves the session to persistent storage on success
     *
     * @param context The application context required for CredentialManager operations
     * @param onSuccess Callback invoked when Google Sign-In succeeds
     */
    fun signInWithGoogle(context: Context, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _isLoading.value = true
            _authError.value = null

            val googleSignInManager = GoogleSignInManager(context)
            val result = googleSignInManager.signIn()

            result
                .onSuccess {
                    val sessionJson = authRepository.serializeCurrentSession()
                    sessionJson?.let { saveSession(it) }
                    onSuccess()
                }
                .onFailure { error ->
                    Log.e("SessionViewModel", "Google Sign-In failed: ${error.message}", error)
                    _authError.value = error.message ?: "Google Sign-In failed"
                }

            _isLoading.value = false
        }
    }
}