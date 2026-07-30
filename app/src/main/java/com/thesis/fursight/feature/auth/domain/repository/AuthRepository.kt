package com.thesis.fursight.feature.auth.domain.repository

import com.thesis.fursight.core.domain.CurrentUserProvider
import com.thesis.fursight.core.model.GoogleSignInProfile

interface AuthRepository : CurrentUserProvider {
    suspend fun signIn(email: String, password: String): Result<Unit>
    suspend fun signUp(email: String, password: String): Result<Unit>
    suspend fun signOut(): Result<Unit>
    suspend fun restoreSavedSession(): Boolean
    suspend fun saveSession(sessionJson: String, rememberMe: Boolean)
    suspend fun sendPasswordResetEmail(email: String): Result<Unit>
    suspend fun verifyPasswordResetOtp(email: String, otp: String): Result<Unit>
    suspend fun updatePasswordAfterReset(newPassword: String): Result<Unit>
    suspend fun updatePasswordWithMetadata(newPassword: String): Result<Unit>
    suspend fun verifyOtp(email: String, otp: String): Result<Unit>
    suspend fun resendConfirmationEmail(email: String): Result<Unit>
    suspend fun signInWithGoogle(): Result<GoogleSignInProfile>
    suspend fun linkGoogleIdentity(): Result<Unit>
    fun isGoogleUser(): Boolean
    fun hasPassword(): Boolean
    fun getHasPasswordFromMetadata(): Boolean
    fun serializeCurrentSession(): String?
}
