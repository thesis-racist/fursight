package com.thesis.fursight.feature.auth.data.repository

import android.app.Activity
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.thesis.fursight.core.model.AuthenticatedUser
import com.thesis.fursight.feature.auth.data.local.SessionStore
import com.thesis.fursight.feature.auth.data.remote.GoogleSignInManager
import com.thesis.fursight.feature.auth.data.remote.SupabaseAuthDataSource
import com.thesis.fursight.feature.auth.domain.model.AuthFailure
import com.thesis.fursight.feature.auth.domain.model.GoogleSignInProfile
import com.thesis.fursight.feature.auth.domain.repository.AuthRepository
import io.github.jan.supabase.auth.exception.AuthErrorCode
import io.github.jan.supabase.auth.exception.AuthRestException
import io.github.jan.supabase.auth.exception.AuthWeakPasswordException
import io.github.jan.supabase.exceptions.HttpRequestException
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

    override suspend fun signInWithGoogle(activity: Activity): Result<GoogleSignInProfile> =
        googleSignInManager.signIn(activity).mapAuthError()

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
     * Translates transport failures and [AuthRestException] into [AuthFailure]
     * subtypes so no SDK type escapes the data layer.
     *
     * [AuthRestException] is checked first so a server answer such as invalid
     * credentials always wins over the transport check below. Verified against
     * supabase-kt 3.0.2 bytecode (`javap` on `supabase-kt-release.aar`):
     * `RestException extends Exception` and `HttpRequestException extends
     * Exception` are siblings, so a pure [AuthRestException] does not match
     * [hasNetworkCause] today; the auth-first order keeps that guarantee even
     * if the library ever nests causes or changes the hierarchy.
     * Genuine transport failures (DNS, refused connection, timeout) carry no
     * [AuthRestException] type, so they still fall through to the network mapping.
     *
     * Transport detection covers [HttpRequestException] — the wrapper supabase-kt 3.0.2
     * throws for failed Ktor-level HTTP calls. It extends plain [Exception] rather than
     * [IOException] and carries no nested cause, so an [IOException]-only check never
     * matches it and offline requests fall through to a generic message. [IOException]
     * is still matched because Credential Manager and the Google flow surface raw
     * transport exceptions.
     *
     * [GetCredentialCancellationException] means the user dismissed the Google account
     * picker. It maps to [AuthFailure.Cancelled] so the UI stays silent instead of
     * showing the generic Google fallback. `toCredentialFailure` never wraps it in an
     * [IOException], so a dismissal is never misreported as a connectivity problem.
     *
     * [AuthWeakPasswordException] is checked before the generic [AuthRestException] mapping
     * since it is a subclass.
     *
     * [CancellationException] is always re-thrown — runCatching swallows it
     * by default, which would silently cancel coroutines without propagating
     * the cancellation up the coroutine hierarchy as expected.
     */
    private fun Throwable.toAuthFailure(): AuthFailure? {
        if (this is CancellationException) throw this

        if (this is GetCredentialCancellationException) {
            return AuthFailure.Cancelled()
        }

        if (this is AuthRestException) {
            if (this is AuthWeakPasswordException || errorCode == AuthErrorCode.WeakPassword) {
                return AuthFailure.WeakPassword()
            }
            return when (errorCode) {
                AuthErrorCode.InvalidCredentials   -> AuthFailure.InvalidCredentials()
                AuthErrorCode.EmailNotConfirmed    -> AuthFailure.EmailNotConfirmed()
                AuthErrorCode.OtpExpired           -> AuthFailure.InvalidOrExpiredOtp()
                AuthErrorCode.OverRequestRateLimit,
                AuthErrorCode.OverEmailSendRateLimit -> AuthFailure.RateLimited()
                // Supabase only returns these for an already-confirmed address; an
                // unconfirmed duplicate is deliberately answered with fake success.
                AuthErrorCode.EmailExists,
                AuthErrorCode.UserAlreadyExists    -> AuthFailure.EmailAlreadyRegistered()
                else                               -> null
            }
        }

        if (hasNetworkCause()) {
            return AuthFailure.NetworkUnavailable()
        }

        return null
    }

    private fun Throwable.hasNetworkCause(): Boolean =
        generateSequence<Throwable>(this) { it.cause }.any {
            it is IOException || it is HttpRequestException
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