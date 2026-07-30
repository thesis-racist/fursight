package com.thesis.fursight.feature.auth.data.remote

import com.thesis.fursight.core.network.SupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.OtpType
import io.github.jan.supabase.auth.providers.Google
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.auth.user.UserInfo
import io.github.jan.supabase.auth.user.UserSession
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put


class SupabaseAuthDataSource(
    private val auth: Auth = SupabaseClient.auth
) {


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

    suspend fun linkGoogleIdentity() = withContext(Dispatchers.IO) {
        auth.linkIdentity(Google)
    }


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


}

