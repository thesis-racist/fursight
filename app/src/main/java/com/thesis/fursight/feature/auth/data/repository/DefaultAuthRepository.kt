package com.thesis.fursight.feature.auth.data.repository

import com.thesis.fursight.core.model.AuthenticatedUser
import com.thesis.fursight.feature.auth.data.local.SessionStore
import com.thesis.fursight.feature.auth.data.remote.GoogleSignInManager
import com.thesis.fursight.feature.auth.data.remote.SupabaseAuthDataSource
import com.thesis.fursight.feature.auth.domain.model.AuthFailure
import com.thesis.fursight.feature.auth.domain.model.GoogleSignInProfile
import com.thesis.fursight.feature.auth.domain.repository.AuthRepository
import io.github.jan.supabase.auth.exception.AuthErrorCode
import io.github.jan.supabase.auth.exception.AuthRestException
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withTimeout

class DefaultAuthRepository(
    private val authDataSource: SupabaseAuthDataSource,
    private val sessionStore: SessionStore,
    private val googleSignInManager: GoogleSignInManager
) : AuthRepository {

    override suspend fun signIn(
        email: String,
        password: String
    ): Result<Unit> = runCatching {
        authDataSource.signInWithEmail(email, password)
    }.mapAuthError()

    override suspend fun signUp(
        email: String,
        password: String
    ): Result<Unit> = runCatching {
        authDataSource.signUpWithEmail(email, password)
        Unit
    }.mapAuthError()

    override suspend fun signOut(): Result<Unit> {
        runCatching {
            withTimeout(REMOTE_SIGN_OUT_TIMEOUT_MILLIS) {
                authDataSource.signOut()
            }
        }

        val localFailures = mutableListOf<Throwable>()

        runCatching {
            authDataSource.clearLocalSession()
        }.onFailure(localFailures::add)

        runCatching {
            sessionStore.deleteSession()
        }.onFailure(localFailures::add)

        runCatching {
            googleSignInManager.signOut().getOrThrow()
        }.onFailure(localFailures::add)

        return localFailures.firstOrNull()
            ?.let { Result.failure(it) }
            ?: Result.success(Unit)
    }

    override suspend fun restoreSavedSession(): Boolean {
        if (!sessionStore.hasPersistedSession()) return false
        val session = sessionStore.loadSession() ?: return false

        return runCatching {
            withTimeout(SESSION_RESTORE_TIMEOUT_MILLIS) {
                authDataSource.restoreSession(session)
            }
            true
        }.getOrElse {
            runCatching { authDataSource.clearLocalSession() }
            false
        }
    }

    override suspend fun setSessionPersistence(
        rememberMe: Boolean
    ): Result<Unit> = runCatching {
        sessionStore.setPersistence(
            rememberMe = rememberMe,
            currentSession = authDataSource.getCurrentSession()
        )
    }.mapAuthError()

    override suspend fun sendPasswordResetEmail(
        email: String
    ): Result<Unit> = runCatching {
        authDataSource.sendPasswordResetEmail(email)
    }.mapAuthError()

    override suspend fun verifyPasswordResetOtp(
        email: String,
        otp: String
    ): Result<Unit> = runCatching {
        authDataSource.verifyPasswordResetOtp(email, otp)
    }.mapAuthError()

    override suspend fun updatePasswordAfterReset(
        newPassword: String
    ): Result<Unit> = runCatching {
        authDataSource.updatePassword(newPassword)
        signOut().getOrThrow()
    }.mapAuthError()

    override suspend fun updatePasswordWithMetadata(
        newPassword: String
    ): Result<Unit> = runCatching {
        authDataSource.updatePassword(newPassword)
        Unit
    }.mapAuthError()

    override suspend fun verifyOtp(
        email: String,
        otp: String
    ): Result<Unit> = runCatching {
        authDataSource.verifyOtp(email, otp)
    }.mapAuthError()

    override suspend fun resendConfirmationEmail(
        email: String
    ): Result<Unit> = runCatching {
        authDataSource.resendConfirmationEmail(email)
    }.mapAuthError()

    override suspend fun signInWithGoogle(): Result<GoogleSignInProfile> =
        googleSignInManager.signIn()

    override suspend fun linkGoogleIdentity(): Result<Unit> = runCatching {
        authDataSource.linkGoogleIdentity()
        Unit
    }.mapAuthError()

    override fun isGoogleUser(): Boolean = authDataSource.isGoogleUser()
    override fun hasPassword(): Boolean = authDataSource.hasPassword()
    override fun getHasPasswordFromMetadata(): Boolean =
        authDataSource.getHasPasswordFromMetadata()

    override fun getCurrentUser(): AuthenticatedUser? =
        authDataSource.getCurrentUserInfo()?.let {
            AuthenticatedUser(it.id, it.email)
        }

    companion object {
        private const val REMOTE_SIGN_OUT_TIMEOUT_MILLIS = 3_000L
        private const val SESSION_RESTORE_TIMEOUT_MILLIS = 15_000L
    }

    // ── Private helpers ───────────────────────────────────────────────────────

    /**
     * Translates [AuthRestException] and [IOException] into [AuthFailure]
     * subtypes so no SDK type escapes the data layer.
     *
     * [CancellationException] is always re-thrown — runCatching swallows it
     * by default, which would silently cancel coroutines without propagating
     * the cancellation up the coroutine hierarchy as expected.
     */
    private fun Throwable.toAuthFailure(): AuthFailure? {
        if (this is CancellationException) throw this

        if (this is IOException || cause is IOException) {
            return AuthFailure.NetworkUnavailable()
        }

        if (this is AuthRestException) {
            return when (errorCode) {
                AuthErrorCode.InvalidCredentials   -> AuthFailure.InvalidCredentials()
                AuthErrorCode.EmailNotConfirmed    -> AuthFailure.EmailNotConfirmed()
                AuthErrorCode.OtpExpired           -> AuthFailure.InvalidOrExpiredOtp()
                AuthErrorCode.OverRequestRateLimit,
                AuthErrorCode.OverEmailSendRateLimit -> AuthFailure.RateLimited()
                else                               -> null
            }
        }

        return null
    }

    private fun <T> Result<T>.mapAuthError(): Result<T> =
        mapFailure { it.toAuthFailure() ?: it }

    private fun <T> Result<T>.mapFailure(
        transform: (Throwable) -> Throwable
    ): Result<T> = fold(
        onSuccess = { this },
        onFailure = { Result.failure(transform(it)) }
    )
}