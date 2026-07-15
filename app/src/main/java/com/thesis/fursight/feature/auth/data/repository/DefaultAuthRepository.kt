package com.thesis.fursight.feature.auth.data.repository

import com.thesis.fursight.core.model.AuthenticatedUser
import com.thesis.fursight.core.model.GoogleSignInProfile
import com.thesis.fursight.feature.auth.data.local.SessionStore
import com.thesis.fursight.feature.auth.data.remote.GoogleSignInManager
import com.thesis.fursight.feature.auth.data.remote.SignInResult
import com.thesis.fursight.feature.auth.data.remote.SignUpResult
import com.thesis.fursight.feature.auth.data.remote.SupabaseAuthDataSource
import com.thesis.fursight.feature.auth.domain.repository.AuthRepository
import kotlinx.coroutines.flow.first

class DefaultAuthRepository(
    private val authDataSource: SupabaseAuthDataSource,
    private val sessionStore: SessionStore,
    private val googleSignInManager: GoogleSignInManager
) : AuthRepository {
    override suspend fun signIn(email: String, password: String): Result<Unit> = runCatching {
        authDataSource.signInWithEmail(email, password)
    }

    override suspend fun signUp(email: String, password: String): Result<Unit> = runCatching {
        authDataSource.signUpWithEmail(email, password)
    }

    override suspend fun signOut(): Result<Unit> = runCatching {
        authDataSource.signOut()
        sessionStore.clearSession()
        googleSignInManager.signOut()
    }

    override suspend fun restoreSavedSession(): Boolean {
        val sessionJson = sessionStore.sessionJson.first()
        if (sessionJson.isNullOrBlank()) return false
        return runCatching {
            val session = authDataSource.deserializeSession(sessionJson) ?: return false
            authDataSource.restoreSession(session)
            true
        }.getOrDefault(false)
    }

    override suspend fun saveSession(sessionJson: String, rememberMe: Boolean) {
        sessionStore.setRememberMe(rememberMe)
        if (rememberMe) sessionStore.saveSessionJson(sessionJson) else sessionStore.clearSession()
    }

    override suspend fun sendPasswordResetEmail(email: String): Result<Unit> = runCatching { authDataSource.sendPasswordResetEmail(email) }
    override suspend fun verifyPasswordResetOtp(email: String, otp: String): Result<Unit> = runCatching { authDataSource.verifyPasswordResetOtp(email, otp) }
    override suspend fun updatePasswordAfterReset(newPassword: String): Result<Unit> = runCatching { authDataSource.updatePassword(newPassword) }
    override suspend fun updatePasswordWithMetadata(newPassword: String): Result<Unit> = runCatching { authDataSource.updatePassword(newPassword) }
    override suspend fun verifyOtp(email: String, otp: String): Result<Unit> = runCatching { authDataSource.verifyOtp(email, otp) }
    override suspend fun resendConfirmationEmail(email: String): Result<Unit> = runCatching { authDataSource.resendConfirmationEmail(email) }
    override suspend fun signInWithGoogle(): Result<GoogleSignInProfile> = googleSignInManager.signIn()
    override suspend fun linkGoogleIdentity(): Result<Unit> = runCatching { authDataSource.linkGoogleIdentity() }

    override suspend fun checkEmailProvider(email: String): Result<AuthRepository.EmailProviderInfo> =
        authDataSource.checkEmailProvider(email).map { info ->
            AuthRepository.EmailProviderInfo(info.exists, info.providers, info.isVerified, info.hasPassword)
        }

    override suspend fun signInWithVerificationCheck(email: String, password: String): AuthRepository.SignInResult =
        when (val result = authDataSource.signInWithVerificationCheck(email, password)) {
            is SignInResult.Success -> AuthRepository.SignInResult.Success
            is SignInResult.NeedsVerification -> AuthRepository.SignInResult.NeedsVerification(result.email)
        }

    override suspend fun signUpWithVerificationCheck(email: String, password: String): AuthRepository.SignUpResult =
        when (val result = authDataSource.signUpWithVerificationCheck(email, password)) {
            is SignUpResult.Success -> AuthRepository.SignUpResult.Success
            is SignUpResult.NeedsVerification -> AuthRepository.SignUpResult.NeedsVerification(result.email)
            is SignUpResult.Error -> AuthRepository.SignUpResult.Error(result.throwable)
        }

    override fun isGoogleUser(): Boolean = authDataSource.isGoogleUser()
    override fun hasPassword(): Boolean = authDataSource.hasPassword()
    override fun getHasPasswordFromMetadata(): Boolean = authDataSource.getHasPasswordFromMetadata()
    override fun getCurrentUser(): AuthenticatedUser? = authDataSource.getCurrentUserInfo()?.let { AuthenticatedUser(it.id, it.email) }
    override fun serializeCurrentSession(): String? = authDataSource.getCurrentSession()?.let(authDataSource::serializeSession)
    override fun isUserAlreadyRegisteredError(error: Throwable): Boolean {
        val message = error.message?.lowercase() ?: return false
        return listOf(
            "user already registered",
            "user_already_exists",
            "identity already exists",
            "provider is already linked",
            "unique constraint",
            "duplicate key"
        ).any(message::contains)
    }
}
