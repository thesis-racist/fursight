package com.learning.multipet.data

import android.util.Log
import io.github.jan.supabase.auth.user.UserInfo
import io.github.jan.supabase.auth.user.UserSession
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.OtpType
import io.github.jan.supabase.auth.providers.Google
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.auth.providers.builtin.IDToken
import io.github.jan.supabase.postgrest.postgrest
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.android.Android
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/**
 * Sealed class representing the result of a sign-in attempt.
 */
sealed class SignInResult {
    data object Success : SignInResult()
    data class NeedsVerification(val email: String) : SignInResult()
}

/**
 * Sealed class representing the result of a sign-up attempt.
 */
sealed class SignUpResult {
    data class Success(val userInfo: UserInfo?) : SignUpResult()
    data class NeedsVerification(val email: String) : SignUpResult()
    data class Error(val throwable: Throwable) : SignUpResult()
}

/**
 * Repository class that encapsulates all Supabase authentication operations.
 * This class provides a clean API for sign-in, sign-up, and sign-out operations,
 * handling errors and returning results in a type-safe manner.
 *
 * @param auth The Supabase Auth module for performing authentication operations
 */
class AuthRepository(
    private val auth: Auth = SupabaseClient.auth
) {

    /**
     * Checks if an exception indicates the email is not confirmed (unverified account).
     *
     * @param exception The exception thrown during authentication
     * @return true if the error indicates email not confirmed
     */
    fun isEmailNotConfirmedError(exception: Exception): Boolean {
        val message = exception.message?.lowercase() ?: return false
        return message.contains("email not confirmed") ||
               message.contains("email_not_confirmed") ||
               message.contains("user is not confirmed")
    }

    /**
     * Checks if an error indicates that a user is already registered.
     * This handles both Exception and Throwable types for compatibility.
     *
     * @param error The error thrown during authentication
     * @return true if the error indicates user already registered
     */
    fun isUserAlreadyRegisteredError(error: Throwable): Boolean {
        val message = error.message?.lowercase() ?: return false
        return message.contains("user already registered") ||
               message.contains("user_already_exists") ||
               message.contains("identity already exists") ||
               message.contains("provider is already linked") ||
               message.contains("unique constraint") ||
               message.contains("duplicate key")
    }

    /**
     * Signs in with email/password with automatic detection of unverified accounts.
     * Returns NeedsVerification if the email is not confirmed.
     *
     * @param email The user's email address
     * @param password The user's password
     * @return SignInResult indicating success or verification needed
     */
    suspend fun signInWithVerificationCheck(email: String, password: String): SignInResult {
        return try {
            auth.signInWith(Email) {
                this.email = email
                this.password = password
            }
            SignInResult.Success
        } catch (e: Exception) {
            if (isEmailNotConfirmedError(e)) {
                // User exists but email not verified
                SignInResult.NeedsVerification(email)
            } else {
                // Other error - wrap in Result and throw
                throw e
            }
        }
    }

    /**
     * Signs up with automatic handling of existing accounts.
     * Checks if email already exists with any provider before attempting sign-up.
     * If user already exists but is unverified, resends confirmation and returns NeedsVerification.
     * If user already exists and is verified, returns an error.
     *
     * @param email The user's email address
     * @param password The user's password
     * @return SignUpResult indicating success, verification needed, or error
     */
    suspend fun signUpWithVerificationCheck(email: String, password: String): SignUpResult {
        Log.d("AuthRepository", "signUpWithVerificationCheck START for: $email")
        
        // First, check if email already exists with any provider
        val providerCheck = checkEmailProvider(email).getOrNull()
        Log.d("AuthRepository", "providerCheck result: $providerCheck")
        
        if (providerCheck != null && providerCheck.exists) {
            Log.d("AuthRepository", "Email exists - checking provider type")
            
            // Email exists - check if it's Google-only
            if ("google" in providerCheck.providers && "email" !in providerCheck.providers) {
                Log.d("AuthRepository", "Google-only account detected - returning Error")
                return SignUpResult.Error(
                    Exception("This email is already linked to a Google account. Please sign in with 'Continue with Google'.")
                )
            }
            // Email exists with email provider
            if ("email" in providerCheck.providers && providerCheck.isVerified) {
                Log.d("AuthRepository", "Verified email account detected - returning Error")
                return SignUpResult.Error(
                    Exception("An account with this email already exists. Please log in instead.")
                )
            }
            // Defensive: If providers list is empty but account exists, we don't know the type
            // Default to safe error message rather than trying to sign up
            if (providerCheck.providers.isEmpty()) {
                Log.d("AuthRepository", "Empty providers list but account exists - returning Error")
                return SignUpResult.Error(
                    Exception("An account with this email already exists. Please log in instead.")
                )
            }
            // User exists but is unverified - resend OTP and go to verification
            Log.d("AuthRepository", "Unverified email account detected - resending OTP")
            val resendResult = resendConfirmationEmail(email)
            return if (resendResult.isSuccess) {
                SignUpResult.NeedsVerification(email)
            } else {
                SignUpResult.Error(
                    Exception("An account with this email already exists but is unverified. Please check your email or try logging in.")
                )
            }
        }

        // Email doesn't exist - proceed with normal sign-up
        Log.d("AuthRepository", "Email not found - proceeding with sign-up")
        return try {
            val result = auth.signUpWith(Email) {
                this.email = email
                this.password = password
            }
            Log.d("AuthRepository", "Sign-up successful")
            SignUpResult.Success(result)
        } catch (e: Exception) {
            Log.e("AuthRepository", "Sign-up failed: ${e.message}")
            if (isUserAlreadyRegisteredError(e)) {
                val errorMessage = e.message ?: ""
                if (errorMessage.contains("provider", ignoreCase = true) || 
                    errorMessage.contains("google", ignoreCase = true) ||
                    errorMessage.contains("identity", ignoreCase = true)) {
                    SignUpResult.Error(
                        Exception("This email is already linked to a Google account. Please sign in with 'Continue with Google'.")
                    )
                } else {
                    SignUpResult.Error(
                        Exception("An account with this email already exists. Please log in instead.")
                    )
                }
            } else {
                SignUpResult.Error(e)
            }
        }
    }

    /**
     * Signs in an existing user with email and password.
     *
     * @param email The user's email address
     * @param password The user's password
     * @return Result indicating success or failure of the sign-in operation
     */
    suspend fun signIn(email: String, password: String): Result<Unit> {
        return try {
            auth.signInWith(Email) {
                this.email = email
                this.password = password
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Signs up a new user with email and password.
     *
     * @param email The user's email address
     * @param password The user's password
     * @return Result containing the UserInfo on success, or an exception on failure
     */
    suspend fun signUp(email: String, password: String): Result<UserInfo?> {
        return try {
            val result = auth.signUpWith(Email) {
                this.email = email
                this.password = password
            }
            Result.success(result)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Signs out the currently authenticated user.
     *
     * @return Result indicating success or failure of the sign-out operation
     */
    suspend fun signOut(): Result<Unit> {
        return try {
            auth.signOut()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Retrieves the current active session if one exists.
     *
     * @return The current UserSession, or null if no user is signed in
     */
    fun getCurrentSession(): UserSession? {
        return auth.currentSessionOrNull()
    }

    /**
     * Serializes the current session to a JSON string for storage.
     *
     * @return JSON string representation of the session, or null if no session exists
     */
    fun serializeCurrentSession(): String? {
        return getCurrentSession()?.let { session ->
            Json.encodeToString(session)
        }
    }

    /**
     * Deserializes a session JSON string into a UserSession object.
     *
     * @param json The JSON string containing the serialized session
     * @return The deserialized UserSession, or null if parsing fails
     */
    fun deserializeSession(json: String): UserSession? {
        return try {
            Json.decodeFromString<UserSession>(json)
        } catch (e: Exception) {
            null
        }
    }

    /**
     * Restores a session from JSON string into the Supabase Auth module.
     * This should be called on app startup to restore the previous session.
     *
     * @param sessionJson The JSON string containing the serialized session
     * @return true if session was successfully restored, false otherwise
     */
    suspend fun restoreSession(sessionJson: String): Boolean {
        return try {
            val session = deserializeSession(sessionJson)
            session?.let {
                auth.importSession(it)
                Log.d("AuthRepository", "Session restored successfully")
                true
            } ?: false
        } catch (e: Exception) {
            Log.e("AuthRepository", "Failed to restore session: ${e.message}", e)
            false
        }
    }

    /**
     * Resends the confirmation email for signup using the "Confirm Sign Up" template.
     * This triggers the Confirm Sign Up email with OTP to be sent again.
     *
     * @param email The email address to resend the confirmation to
     * @return Result indicating success or failure
     */
    suspend fun resendConfirmationEmail(email: String): Result<Unit> {
        return try {
            auth.resendEmail(OtpType.Email.SIGNUP, email)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Verifies the 6-digit OTP code entered by the user for signup confirmation.
     * Upon successful verification, the user will be authenticated.
     *
     * @param email The email address the OTP was sent to
     * @param otp The 6-digit OTP code entered by the user
     * @return Result indicating success or failure of the OTP verification
     */
    suspend fun verifyOtp(email: String, otp: String): Result<Unit> {
        return try {
            auth.verifyEmailOtp(OtpType.Email.SIGNUP, email, otp)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Gets the current authenticated user's information from Supabase Auth.
     *
     * @return UserInfo if a user is authenticated, null otherwise
     */
    fun getCurrentUserInfo(): UserInfo? {
        return auth.currentUserOrNull()
    }

    /**
     * Checks if the current user signed in via Google.
     *
     * @return true if the user has a Google provider identity
     */
    fun isGoogleUser(): Boolean {
        val user = auth.currentUserOrNull() ?: return false
        val identities = user.identities ?: return false
        return identities.any { it.provider == "google" }
    }

    /**
     * Signs in a user with a Google ID token obtained from Android Credential Manager.
     *
     * This method exchanges a Google ID token for a Supabase session using the
     * signInWithIdToken authentication flow. The Google ID token should be obtained
     * via the Android Credential Manager's GetGoogleIdOption.
     *
     * @param idToken The Google ID token from CredentialManager
     * @return Result indicating success or failure of the sign-in operation
     */
    suspend fun signInWithGoogle(idToken: String): Result<Unit> {
        return try {
            auth.signInWith(IDToken) {
                this.idToken = idToken
                provider = Google
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Data class containing email provider information.
     *
     * @property exists Whether the email exists in the auth system
     * @property providers List of linked providers (google, email)
     * @property isVerified Whether the email is verified
     */
    data class EmailProviderInfo(
        val exists: Boolean,
        val providers: List<String>,
        val isVerified: Boolean,
        val hasPassword: Boolean
    )

    /**
     * Response data class for Edge Function check-user-identity
     */
    @kotlinx.serialization.Serializable
    data class CheckUserIdentityResponse(
        val exists: Boolean = false,
        val providers: List<String> = emptyList(),
        val isVerified: Boolean = false,
        val hasPassword: Boolean = false
    )

    /**
     * Checks what authentication providers are linked to an email address.
     * Uses Supabase RPC to securely query auth.users table via database function.
     *
     * @param email The email address to check
     * @return Result containing EmailProviderInfo, or failure if check fails
     */
    suspend fun checkEmailProvider(email: String): Result<EmailProviderInfo> {
        return try {
            Log.d("AuthRepository", "checkEmailProvider START for: $email")
            
            // Call the database function via RPC
            val result = SupabaseClient.client.postgrest.rpc(
                function = "check_user_identity",
                parameters = buildJsonObject {
                    put("p_email", email)
                }
            )
            
            Log.d("AuthRepository", "RPC response data: ${result.data}")
            
            // Parse the JSON response
            val json = Json { ignoreUnknownKeys = true }
            val responseData = result.data?.toString() ?: "{}"
            val data = json.decodeFromString<CheckUserIdentityResponse>(responseData)
            
            Log.d("AuthRepository", "Parsed result - exists: ${data.exists}, providers: ${data.providers}, isVerified: ${data.isVerified}, hasPassword: ${data.hasPassword}")
            
            Result.success(EmailProviderInfo(
                exists = data.exists,
                providers = data.providers,
                isVerified = data.isVerified,
                hasPassword = data.hasPassword
            ))
        } catch (e: Exception) {
            Log.e("AuthRepository", "checkEmailProvider FAILED: ${e.message}", e)
            Result.failure(e)
        }
    }

    /**
     * Links a Google identity to the currently authenticated email/password account.
     * User must already be authenticated with email/password before calling this.
     *
     * @return Result indicating success or failure of the linking operation
     */
    suspend fun linkGoogleIdentity(): Result<Unit> {
        return try {
            auth.linkIdentity(Google)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Updates the current user's password.
     * Used to add a password to Google-only accounts.
     *
     * @param newPassword The new password to set
     * @return Result indicating success or failure
     */
    suspend fun updatePassword(newPassword: String): Result<Unit> {
        return try {
            auth.updateUser {
                password = newPassword
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Updates the current user's password AND sets has_password in user_metadata.
     * This ensures the password flag persists across sessions and devices.
     *
     * @param newPassword The new password to set
     * @return Result indicating success or failure
     */
    suspend fun updatePasswordWithMetadata(newPassword: String): Result<Unit> {
        return try {
            auth.updateUser {
                password = newPassword
                data = buildJsonObject {
                    put("has_password", true)
                }
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Checks if the current user has a password by reading user_metadata.
     * This works across devices and persists after logout/login.
     *
     * @return true if user has password metadata flag set, false otherwise
     */
    fun getHasPasswordFromMetadata(): Boolean {
        val user = auth.currentUserOrNull() ?: return false
        val rawMetadata = user.userMetadata?.get("has_password")
        return rawMetadata?.toString()?.toBooleanStrictOrNull() ?: false
    }

    /**
     * Checks if the current user has a password.
     * Uses both email identity check and metadata flag for reliability.
     * This handles cases where a Google user adds a password (metadata is set
     * but email identity may not be immediately visible).
     *
     * @return true if user has password, false otherwise
     */
    fun hasPassword(): Boolean {
        val user = auth.currentUserOrNull() ?: return false
        // Check for email identity
        val hasEmailIdentity = user.identities?.any { it.provider == "email" } == true
        // Also check metadata flag (set when password is added to Google account)
        val rawMetadata = user.userMetadata?.get("has_password")
        val hasPasswordMetadata = rawMetadata?.toString()?.toBooleanStrictOrNull() ?: false
        return hasEmailIdentity || hasPasswordMetadata
    }

    /**
     * Sends a password reset email with 6-digit OTP to the provided email address.
     * Uses the "Recovery" email template in Supabase.
     *
     * @param email The email address of the account to reset
     * @return Result indicating success or failure
     */
    suspend fun sendPasswordResetEmail(email: String): Result<Unit> {
        return try {
            auth.resetPasswordForEmail(email, redirectUrl = null)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Verifies the 6-digit OTP code for password reset (recovery flow).
     * Uses verifyEmailOtp with OtpType.Email.RECOVERY.
     *
     * @param email The email address the OTP was sent to
     * @param otp The 6-digit OTP code entered by the user
     * @return Result indicating success or failure of the OTP verification
     */
    suspend fun verifyPasswordResetOtp(email: String, otp: String): Result<Unit> {
        return try {
            auth.verifyEmailOtp(OtpType.Email.RECOVERY, email, otp)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Updates the current user's password after OTP verification.
     * Also sets has_password in metadata for persistence across devices.
     * Requires an active session (user must be signed in after OTP verification).
     *
     * @param newPassword The new password to set (min 6 characters recommended)
     * @return Result indicating success or failure
     */
    suspend fun updatePasswordAfterReset(newPassword: String): Result<Unit> {
        return try {
            auth.updateUser {
                password = newPassword
                data = buildJsonObject {
                    put("has_password", true)
                }
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
