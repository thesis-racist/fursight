package com.thesis.fursight.feature.auth.domain.repository

import io.github.jan.supabase.auth.user.UserInfo

/**
 * Repository interface for authentication operations.
 * Pure Kotlin — implementations reside in the data layer.
 */
interface AuthRepository {
    suspend fun signIn(email: String, password: String): Result<Unit>
    suspend fun signUp(email: String, password: String): Result<Unit>
    suspend fun signOut(): Result<Unit>
    suspend fun restoreSession(sessionJson: String): Boolean
    suspend fun saveSession(sessionJson: String, rememberMe: Boolean)
    suspend fun sendPasswordResetEmail(email: String): Result<Unit>
    suspend fun verifyPasswordResetOtp(email: String, otp: String): Result<Unit>
    suspend fun updatePasswordAfterReset(newPassword: String): Result<Unit>
    suspend fun updatePasswordWithMetadata(newPassword: String): Result<Unit>
    suspend fun verifyOtp(email: String, otp: String): Result<Unit>
    suspend fun resendConfirmationEmail(email: String): Result<Unit>
    suspend fun signInWithGoogle(idToken: String): Result<Unit>
    suspend fun linkGoogleIdentity(): Result<Unit>
    suspend fun checkEmailProvider(email: String): Result<EmailProviderInfo>
    suspend fun signInWithVerificationCheck(email: String, password: String): SignInResult
    suspend fun signUpWithVerificationCheck(email: String, password: String): SignUpResult
    fun isGoogleUser(): Boolean
    fun hasPassword(): Boolean
    fun getHasPasswordFromMetadata(): Boolean
    fun getCurrentUserId(): String?
    fun getCurrentUserEmail(): String?
    fun getCurrentUserInfo(): UserInfo?
    fun serializeCurrentSession(): String?
    fun getProviderCheckEnabled(): Boolean
    fun isUserAlreadyRegisteredError(error: Throwable): Boolean

    data class EmailProviderInfo(
        val exists: Boolean,
        val providers: List<String>,
        val isVerified: Boolean,
        val hasPassword: Boolean
    )

    sealed class SignInResult {
        data object Success : SignInResult()
        data class NeedsVerification(val email: String) : SignInResult()
    }

    sealed class SignUpResult {
        data class Success(val userInfo: UserInfo?) : SignUpResult()
        data class NeedsVerification(val email: String) : SignUpResult()
        data class Error(val throwable: Throwable) : SignUpResult()
    }
}
