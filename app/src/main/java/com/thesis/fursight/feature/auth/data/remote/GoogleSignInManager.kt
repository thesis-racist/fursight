package com.thesis.fursight.feature.auth.data.remote

import android.app.Activity
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.util.Base64
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.GetCredentialResponse
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.thesis.fursight.BuildConfig
import com.thesis.fursight.feature.auth.domain.model.GoogleSignInProfile
import com.thesis.fursight.core.network.SupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.exception.AuthRestException
import io.github.jan.supabase.auth.providers.Google
import io.github.jan.supabase.auth.providers.builtin.IDToken
import java.io.IOException
import java.security.MessageDigest
import java.security.SecureRandom
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext


class GoogleSignInManager(
    private val context: Context,
    private val auth: Auth = SupabaseClient.auth
) {


    private val credentialManager = CredentialManager.create(context)


    /**
     * Launches the Credential Manager bottom sheet with [activity] so the picker can
     * attach on every OS level. Callers must pass the foreground Activity — the Koin
     * application context is kept only for [CredentialManager.create] and the offline
     * check. On Android 11 + older GMS, a non-Activity context fails instantly with no
     * picker, which is exactly the Realme 5 Pro symptom this fixes.
     */
    suspend fun signIn(activity: Activity): Result<GoogleSignInProfile> =
        withContext(Dispatchers.IO) {
            try {
                val rawNonce = generateRawNonce()
                val hashedNonce = sha256Hex(rawNonce)
                val googleIdOption = GetGoogleIdOption.Builder()
                    .setServerClientId(BuildConfig.GOOGLE_WEB_CLIENT_ID)
                    .setFilterByAuthorizedAccounts(false)
                    .setAutoSelectEnabled(false)
                    .setNonce(hashedNonce)
                    .build()

                val request = GetCredentialRequest.Builder()
                    .addCredentialOption(googleIdOption)
                    .build()

                val result = credentialManager.getCredential(activity, request)

                handleSignIn(result, rawNonce)
            } catch (e: Exception) {
                // Diagnostic only: class + sanitized message. Never log tokens, emails,
                // health notes, or provider payloads (security conventions).
                Log.w(TAG, "Google sign-in failed: ${e.javaClass.simpleName}: ${e.message}")
                Result.failure(e.toCredentialFailure(::isNetworkAvailable))
            }
        }


    private fun isNetworkAvailable(): Boolean {
        return try {
            val manager = context.getSystemService(ConnectivityManager::class.java)
                ?: return true
            val network = manager.activeNetwork ?: return false
            val capabilities = manager.getNetworkCapabilities(network) ?: return false
            capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        } catch (e: SecurityException) {
            Log.w(TAG, "Network check missing permission: ${e.javaClass.simpleName}")
            true
        }
    }


    private suspend fun handleSignIn(
        result: GetCredentialResponse,
        rawNonce: String
    ): Result<GoogleSignInProfile> {
        val credential = result.credential


        if (credential !is CustomCredential) {
            Log.w(TAG, "Google sign-in returned ${credential.javaClass.simpleName}")
            return Result.failure(Exception("Received invalid credential type"))
        }


        if (credential.type != GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
            Log.w(TAG, "Google sign-in returned credential type ${credential.type}")
            return Result.failure(Exception("Received invalid credential type: ${credential.type}"))
        }

        return try {

            val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
            val idToken = googleIdTokenCredential.idToken
            val displayName = googleIdTokenCredential.displayName
            val profilePictureUri = googleIdTokenCredential.profilePictureUri?.toString()


            auth.signInWith(IDToken) {
                this.idToken = idToken
                provider = Google
                nonce = rawNonce
            }

            Result.success(
                GoogleSignInProfile(
                    displayName = displayName,
                    avatarUrl = profilePictureUri
                )
            )
        } catch (e: Exception) {
            Log.w(TAG, "Google ID token exchange failed: ${e.toSignInDiagnostic()}")
            Result.failure(e)
        }
    }

    private fun generateRawNonce(): String {
        val bytes = ByteArray(32)
        SecureRandom().nextBytes(bytes)
        return Base64.encodeToString(bytes, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
    }

    private fun sha256Hex(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }


    suspend fun signOut(): Result<Unit> = withContext(Dispatchers.IO) {
        try {

            credentialManager.clearCredentialState(ClearCredentialStateRequest())
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private companion object {
        const val TAG = "GoogleSignIn"
    }
}
/**
 * Builds a log-safe description of a failed Google ID token exchange: the exception class plus,
 * for Supabase errors, the machine-readable error code and HTTP status. The exception message is
 * deliberately excluded because Auth and transport messages can echo request details, and logs
 * must never carry tokens, emails, or provider payloads.
 */
internal fun Throwable.toSignInDiagnostic(): String = buildString {
    append(this@toSignInDiagnostic.javaClass.simpleName)
    (this@toSignInDiagnostic as? AuthRestException)?.let {
        append(" code=").append(it.error)
        append(" status=").append(it.statusCode)
    }
}

/**
 * Credential Manager reports a transport failure as a
 * [androidx.credentials.exceptions.GetCredentialException] subtype, which extends plain
 * [Exception] and never carries an [IOException] cause. Play Services surfaces the real transport
 * failure internally (logged as `net::ERR_INTERNET_DISCONNECTED`) and then fails the picker, so
 * the repository's cause-chain check cannot classify it and the user sees the generic Google
 * fallback instead of the offline message.
 *
 * Converting to an [IOException] here lets the existing `AuthFailure.NetworkUnavailable` mapping
 * apply. Connectivity is consulted only after Credential Manager has already failed, so a genuinely
 * offline device is distinguished from a user cancellation while online.
 *
 * [CancellationException] and [GetCredentialCancellationException] are passed through untouched so
 * coroutine cancellation still propagates and dismissing the account picker is never misreported
 * as a connectivity problem.
 */
internal fun Throwable.toCredentialFailure(
    isNetworkAvailable: () -> Boolean
): Throwable = when {
    this is CancellationException             -> this
    this is GetCredentialCancellationException -> this
    !isNetworkAvailable()                     -> IOException(this)
    else                                      -> this
}
