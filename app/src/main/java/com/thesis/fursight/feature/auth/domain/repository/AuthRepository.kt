package com.thesis.fursight.feature.auth.domain.repository

import android.app.Activity
import com.thesis.fursight.core.domain.CurrentUserProvider
import com.thesis.fursight.feature.auth.domain.model.GoogleSignInProfile

interface AuthRepository : CurrentUserProvider {
    suspend fun signIn(email: String, password: String): Result<Unit>
    suspend fun signUp(email: String, password: String): Result<Unit>
    suspend fun signOut(): Result<Unit>
    suspend fun restoreSavedSession(): Boolean
    suspend fun setSessionPersistence(rememberMe: Boolean): Result<Unit>
    suspend fun sendPasswordResetEmail(email: String): Result<Unit>
    suspend fun verifyPasswordResetOtp(email: String, otp: String): Result<Unit>
    suspend fun updatePasswordAfterReset(newPassword: String): Result<Unit>
    suspend fun updatePasswordWithMetadata(newPassword: String): Result<Unit>
    suspend fun verifyOtp(email: String, otp: String): Result<Unit>
    suspend fun resendConfirmationEmail(email: String): Result<Unit>
    suspend fun signInWithGoogle(activity: Activity): Result<GoogleSignInProfile>
    suspend fun linkGoogleIdentity(): Result<Unit>
    fun isGoogleUser(): Boolean
    fun hasPassword(): Boolean
    fun getHasPasswordFromMetadata(): Boolean
}
