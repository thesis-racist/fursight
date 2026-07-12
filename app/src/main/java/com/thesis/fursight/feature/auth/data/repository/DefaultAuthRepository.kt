package com.thesis.fursight.feature.auth.data.repository

import android.util.Log
import com.thesis.fursight.feature.auth.data.local.SessionStore
import com.thesis.fursight.feature.auth.data.remote.SupabaseAuthDataSource
import com.thesis.fursight.feature.auth.data.remote.SignInResult
import com.thesis.fursight.feature.auth.data.remote.SignUpResult
import com.thesis.fursight.feature.auth.domain.repository.AuthRepository
import io.github.jan.supabase.auth.user.UserInfo

/**
 * Implementation of [AuthRepository] using Supabase authentication.
 * Acts as the bridge between domain layer and Supabase SDK.
 */
class DefaultAuthRepository(
    private val authDataSource: SupabaseAuthDataSource,
    private val sessionStore: SessionStore
) : AuthRepository {

    override suspend fun signIn(email: String, password: String): Result<Unit> = runCatching {
        authDataSource.signInWithEmail(email, password)
    }

    override suspend fun signUp(email: String, password: String): Result<Unit> = runCatching {
        authDataSource.signUpWithEmail(email, password)
    }

    override suspend fun signOut(): Result<Unit> = runCatching {
        authDataSource.signOut()
    }

    override suspend fun restoreSession(sessionJson: String): Boolean {
        return try {
            val session = authDataSource.deserializeSession(sessionJson) ?: return false
            authDataSource.restoreSession(session)
            true
        } catch (e: Exception) {
            Log.e("DefaultAuthRepository", "Session restore failed: ${e.message}")
            false
        }
    }

    override suspend fun saveSession(sessionJson: String, rememberMe: Boolean) {
        sessionStore.setRememberMe(rememberMe)
        if (rememberMe) {
            sessionStore.saveSessionJson(sessionJson)
        } else {
            sessionStore.clearSession()
        }
    }

    override suspend fun sendPasswordResetEmail(email: String): Result<Unit> = runCatching {
        authDataSource.sendPasswordResetEmail(email)
    }

    override suspend fun verifyPasswordResetOtp(email: String, otp: String): Result<Unit> = runCatching {
        authDataSource.verifyPasswordResetOtp(email, otp)
    }

    override suspend fun updatePasswordAfterReset(newPassword: String): Result<Unit> = runCatching {
        authDataSource.updatePassword(newPassword)
    }

    override suspend fun updatePasswordWithMetadata(newPassword: String): Result<Unit> = runCatching {
        authDataSource.updatePassword(newPassword)
    }

    override suspend fun verifyOtp(email: String, otp: String): Result<Unit> = runCatching {
        authDataSource.verifyOtp(email, otp)
    }

    override suspend fun resendConfirmationEmail(email: String): Result<Unit> = runCatching {
        authDataSource.resendConfirmationEmail(email)
    }

    override suspend fun signInWithGoogle(idToken: String): Result<Unit> = runCatching {
        authDataSource.signInWithGoogle(idToken)
    }

    override suspend fun linkGoogleIdentity(): Result<Unit> = runCatching {
        authDataSource.linkGoogleIdentity()
    }

    override suspend fun checkEmailProvider(email: String): Result<AuthRepository.EmailProviderInfo> {
        return authDataSource.checkEmailProvider(email).map { info ->
            AuthRepository.EmailProviderInfo(
                exists = info.exists,
                providers = info.providers,
                isVerified = info.isVerified,
                hasPassword = info.hasPassword
            )
        }
    }

    override suspend fun signInWithVerificationCheck(email: String, password: String): AuthRepository.SignInResult {
        val result = authDataSource.signInWithVerificationCheck(email, password)
        return when (result) {
            is SignInResult.Success -> AuthRepository.SignInResult.Success
            is SignInResult.NeedsVerification -> AuthRepository.SignInResult.NeedsVerification(result.email)
        }
    }

    override suspend fun signUpWithVerificationCheck(email: String, password: String): AuthRepository.SignUpResult {
        val result = authDataSource.signUpWithVerificationCheck(email, password)
        return when (result) {
            is SignUpResult.Success -> AuthRepository.SignUpResult.Success(result.userInfo)
            is SignUpResult.NeedsVerification -> AuthRepository.SignUpResult.NeedsVerification(result.email)
            is SignUpResult.Error -> AuthRepository.SignUpResult.Error(result.throwable)
        }
    }

    override fun isGoogleUser(): Boolean = authDataSource.isGoogleUser()
    override fun hasPassword(): Boolean = authDataSource.hasPassword()
    override fun getHasPasswordFromMetadata(): Boolean = authDataSource.getHasPasswordFromMetadata()
    override fun getCurrentUserId(): String? = authDataSource.getCurrentUserId()
    override fun getCurrentUserEmail(): String? = authDataSource.getCurrentUserEmail()
    override fun getCurrentUserInfo(): UserInfo? = authDataSource.getCurrentUserInfo()
    override fun serializeCurrentSession(): String? {
        return authDataSource.getCurrentSession()?.let { authDataSource.serializeSession(it) }
    }
    override fun getProviderCheckEnabled(): Boolean = true
    override fun isUserAlreadyRegisteredError(error: Throwable): Boolean {
        val message = error.message?.lowercase() ?: return false
        return message.contains("user already registered") ||
               message.contains("user_already_exists") ||
               message.contains("identity already exists") ||
               message.contains("provider is already linked") ||
               message.contains("unique constraint") ||
               message.contains("duplicate key")
    }
}