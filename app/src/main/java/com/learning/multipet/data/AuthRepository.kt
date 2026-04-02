package com.learning.multipet.data

import io.github.jan.supabase.auth.user.UserInfo
import io.github.jan.supabase.auth.user.UserSession
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.OtpType
import io.github.jan.supabase.auth.providers.Google
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.auth.providers.builtin.IDToken
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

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
    data class Error(val exception: Exception) : SignUpResult()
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
     * Checks if an exception indicates the user already exists (may be unverified).
     *
     * @param exception The exception thrown during authentication
     * @return true if the error indicates user already registered
     */
    fun isUserAlreadyRegisteredError(exception: Exception): Boolean {
        val message = exception.message?.lowercase() ?: return false
        return message.contains("user already registered") ||
               message.contains("user_already_exists") ||
               message.contains("email address is already")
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
     * Signs up with automatic handling of existing unverified accounts.
     * If user already exists but is unverified, resends confirmation and returns NeedsVerification.
     *
     * @param email The user's email address
     * @param password The user's password
     * @return SignUpResult indicating success, verification needed, or error
     */
    suspend fun signUpWithVerificationCheck(email: String, password: String): SignUpResult {
        return try {
            val result = auth.signUpWith(Email) {
                this.email = email
                this.password = password
            }
            SignUpResult.Success(result)
        } catch (e: Exception) {
            if (isUserAlreadyRegisteredError(e)) {
                // User already exists - could be unverified
                // Try to resend confirmation email to check if unverified
                val resendResult = resendConfirmationEmail(email)
                if (resendResult.isSuccess) {
                    // Resend succeeded - user was unverified, needs verification
                    SignUpResult.NeedsVerification(email)
                } else {
                    // Resend failed - user is likely already verified
                    SignUpResult.Error(Exception("An account with this email already exists. Please log in instead."))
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
}
