package com.thesis.fursight.feature.auth.data.remote

import android.util.Log
import com.thesis.fursight.core.network.SupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.OtpType
import io.github.jan.supabase.auth.providers.Google
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.auth.providers.builtin.IDToken
import io.github.jan.supabase.auth.user.UserInfo
import io.github.jan.supabase.auth.user.UserSession
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/**
 * Data source handling all Supabase authentication operations.
 */
class SupabaseAuthDataSource(
    private val auth: Auth = SupabaseClient.auth
) {

    // ========== Core Auth Methods ==========
    suspend fun signInWithEmail(email: String, password: String) = withContext(Dispatchers.IO) {
        auth.signInWith(Email) {
            this.email = email
            this.password = password
        }
    }

    suspend fun signUpWithEmail(email: String, password: String) = withContext(Dispatchers.IO) {
        auth.signUpWith(Email) {
            this.email = email
            this.password = password
        }
    }

    suspend fun signOut() = withContext(Dispatchers.IO) {
        auth.signOut()
    }

    suspend fun restoreSession(session: UserSession) = withContext(Dispatchers.IO) {
        auth.importSession(session)
    }

    fun getCurrentSession(): UserSession? = auth.currentSessionOrNull()

    fun serializeSession(session: UserSession): String = Json.encodeToString(session)

    fun deserializeSession(json: String): UserSession? = try {
        Json.decodeFromString<UserSession>(json)
    } catch (e: Exception) { null }

    suspend fun resendConfirmationEmail(email: String) = withContext(Dispatchers.IO) {
        auth.resendEmail(OtpType.Email.SIGNUP, email)
    }

    suspend fun verifyOtp(email: String, otp: String) = withContext(Dispatchers.IO) {
        auth.verifyEmailOtp(OtpType.Email.SIGNUP, email, otp)
    }

    suspend fun sendPasswordResetEmail(email: String) = withContext(Dispatchers.IO) {
        auth.resetPasswordForEmail(email, redirectUrl = null)
    }

    suspend fun verifyPasswordResetOtp(email: String, otp: String) = withContext(Dispatchers.IO) {
        auth.verifyEmailOtp(OtpType.Email.RECOVERY, email, otp)
    }

    suspend fun updatePassword(newPassword: String) = withContext(Dispatchers.IO) {
        auth.updateUser {
            password = newPassword
            data = buildJsonObject { put("has_password", true) }
        }
    }

    suspend fun signInWithGoogle(idToken: String) = withContext(Dispatchers.IO) {
        auth.signInWith(IDToken) {
            this.idToken = idToken
            provider = Google
        }
    }

    suspend fun linkGoogleIdentity() = withContext(Dispatchers.IO) {
        auth.linkIdentity(Google)
    }

    // ========== User Info Methods ==========
    fun getCurrentUserInfo(): UserInfo? = auth.currentUserOrNull()

    fun isGoogleUser(): Boolean {
        val user = auth.currentUserOrNull() ?: return false
        return user.identities?.any { it.provider == "google" } == true
    }

    fun hasPassword(): Boolean {
        val user = auth.currentUserOrNull() ?: return false
        val hasEmailIdentity = user.identities?.any { it.provider == "email" } == true
        val rawMetadata = user.userMetadata?.get("has_password")
        val hasPasswordMetadata = rawMetadata?.toString()?.toBooleanStrictOrNull() ?: false
        return hasEmailIdentity || hasPasswordMetadata
    }

    fun getHasPasswordFromMetadata(): Boolean {
        val user = auth.currentUserOrNull() ?: return false
        val rawMetadata = user.userMetadata?.get("has_password")
        return rawMetadata?.toString()?.toBooleanStrictOrNull() ?: false
    }

    fun getCurrentUserId(): String? = auth.currentUserOrNull()?.id

    fun getCurrentUserEmail(): String? = auth.currentUserOrNull()?.email

    // ========== Verification Check Methods ==========
    private fun isEmailNotConfirmedError(exception: Exception): Boolean {
        val message = exception.message?.lowercase() ?: return false
        return message.contains("email not confirmed") ||
               message.contains("email_not_confirmed") ||
               message.contains("user is not confirmed")
    }

    private fun isUserAlreadyRegisteredError(error: Throwable): Boolean {
        val message = error.message?.lowercase() ?: return false
        return message.contains("user already registered") ||
               message.contains("user_already_exists") ||
               message.contains("identity already exists") ||
               message.contains("provider is already linked") ||
               message.contains("unique constraint") ||
               message.contains("duplicate key")
    }

    suspend fun signInWithVerificationCheck(email: String, password: String): SignInResult {
        return try {
            auth.signInWith(Email) {
                this.email = email
                this.password = password
            }
            SignInResult.Success
        } catch (e: Exception) {
            if (isEmailNotConfirmedError(e)) {
                SignInResult.NeedsVerification(email)
            } else {
                throw e
            }
        }
    }

    suspend fun signUpWithVerificationCheck(email: String, password: String): SignUpResult {
        Log.d("SupabaseAuthDataSource", "signUpWithVerificationCheck START for: $email")

        val providerCheck = checkEmailProvider(email).getOrNull()
        Log.d("SupabaseAuthDataSource", "providerCheck result: $providerCheck")

        if (providerCheck != null && providerCheck.exists) {
            Log.d("SupabaseAuthDataSource", "Email exists - checking provider type")

            if ("google" in providerCheck.providers && "email" !in providerCheck.providers) {
                Log.d("SupabaseAuthDataSource", "Google-only account detected - returning Error")
                return SignUpResult.Error(
                    Exception("This email is already linked to a Google account. Please sign in with 'Continue with Google'.")
                )
            }
            if ("email" in providerCheck.providers && providerCheck.isVerified) {
                Log.d("SupabaseAuthDataSource", "Verified email account detected - returning Error")
                return SignUpResult.Error(
                    Exception("An account with this email already exists. Please log in instead.")
                )
            }
            if (providerCheck.providers.isEmpty()) {
                Log.d("SupabaseAuthDataSource", "Empty providers list but account exists - returning Error")
                return SignUpResult.Error(
                    Exception("An account with this email already exists. Please log in instead.")
                )
            }

            Log.d("SupabaseAuthDataSource", "Unverified email account detected - resending OTP")
            val resendSuccess = try {
                auth.resendEmail(OtpType.Email.SIGNUP, email)
                true
            } catch (e: Exception) {
                Log.e("SupabaseAuthDataSource", "Failed to resend: ${e.message}")
                false
            }
            return if (resendSuccess) {
                SignUpResult.NeedsVerification(email)
            } else {
                SignUpResult.Error(
                    Exception("An account with this email already exists but is unverified. Please check your email or try logging in.")
                )
            }
        }

        Log.d("SupabaseAuthDataSource", "Email not found - proceeding with sign-up")
        return try {
            val result = auth.signUpWith(Email) {
                this.email = email
                this.password = password
            }
            Log.d("SupabaseAuthDataSource", "Sign-up successful")
            SignUpResult.Success(result)
        } catch (e: Exception) {
            Log.e("SupabaseAuthDataSource", "Sign-up failed: ${e.message}")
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

    // ========== Provider Check Methods ==========
    @Serializable
    data class CheckUserIdentityResponse(
        val exists: Boolean = false,
        val providers: List<String> = emptyList(),
        val isVerified: Boolean = false,
        val hasPassword: Boolean = false
    )

    data class AuthRepositoryInfo(
        val exists: Boolean,
        val providers: List<String>,
        val isVerified: Boolean,
        val hasPassword: Boolean
    )

    suspend fun checkEmailProvider(email: String): Result<AuthRepositoryInfo> = withContext(Dispatchers.IO) {
        try {
            Log.d("SupabaseAuthDataSource", "checkEmailProvider START for: $email")

            val result = SupabaseClient.client.postgrest.rpc(
                function = "check_user_identity",
                parameters = buildJsonObject { put("p_email", email) }
            )

            Log.d("SupabaseAuthDataSource", "RPC response data: ${result.data}")

            val json = Json { ignoreUnknownKeys = true }
            val responseData = result.data?.toString() ?: "{}"
            val data = json.decodeFromString<CheckUserIdentityResponse>(responseData)

            Log.d("SupabaseAuthDataSource", "Parsed result - exists: ${data.exists}, providers: ${data.providers}, isVerified: ${data.isVerified}, hasPassword: ${data.hasPassword}")

            Result.success(AuthRepositoryInfo(
                exists = data.exists,
                providers = data.providers,
                isVerified = data.isVerified,
                hasPassword = data.hasPassword
            ))
        } catch (e: Exception) {
            Log.e("SupabaseAuthDataSource", "checkEmailProvider FAILED: ${e.message}", e)
            Result.failure(e)
        }
    }
}

/**
 * Sealed classes for authentication flow results.
 * These must be top-level to be accessible from both domain and data layers.
 */
sealed class SignInResult {
    data object Success : SignInResult()
    data class NeedsVerification(val email: String) : SignInResult()
}

sealed class SignUpResult {
    data class Success(val userInfo: UserInfo?) : SignUpResult()
    data class NeedsVerification(val email: String) : SignUpResult()
    data class Error(val throwable: Throwable) : SignUpResult()
}