package com.thesis.fursight.feature.auth.data.repository

import com.thesis.fursight.core.model.AuthenticatedUser
import com.thesis.fursight.core.model.GoogleSignInProfile
import com.thesis.fursight.feature.auth.data.local.SessionStore
import com.thesis.fursight.feature.auth.data.remote.GoogleSignInManager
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

    override fun isGoogleUser(): Boolean = authDataSource.isGoogleUser()
    override fun hasPassword(): Boolean = authDataSource.hasPassword()
    override fun getHasPasswordFromMetadata(): Boolean = authDataSource.getHasPasswordFromMetadata()
    override fun getCurrentUser(): AuthenticatedUser? = authDataSource.getCurrentUserInfo()?.let { AuthenticatedUser(it.id, it.email) }
    override fun serializeCurrentSession(): String? = authDataSource.getCurrentSession()?.let(authDataSource::serializeSession)
}