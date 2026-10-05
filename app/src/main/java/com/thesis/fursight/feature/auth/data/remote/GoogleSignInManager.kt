package com.thesis.fursight.feature.auth.data.remote

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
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
import io.github.jan.supabase.auth.providers.Google
import io.github.jan.supabase.auth.providers.builtin.IDToken
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext


class GoogleSignInManager(
    private val context: Context,
    private val auth: Auth = SupabaseClient.auth
) {


    private val credentialManager = CredentialManager.create(context)


    suspend fun signIn(): Result<GoogleSignInProfile> = withContext(Dispatchers.IO) {
        try {

            val googleIdOption = GetGoogleIdOption.Builder()
                .setServerClientId(BuildConfig.GOOGLE_WEB_CLIENT_ID)
                .setFilterByAuthorizedAccounts(false)
                .setAutoSelectEnabled(false)
                .build()


            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()


            val result = credentialManager.getCredential(context, request)


            handleSignIn(result)
        } catch (e: Exception) {
            Result.failure(e.toCredentialFailure(::isNetworkAvailable))
        }
    }


    private fun isNetworkAvailable(): Boolean {
        val manager = context.getSystemService(ConnectivityManager::class.java)
            ?: return true
        val network = manager.activeNetwork ?: return false
        val capabilities = manager.getNetworkCapabilities(network) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }


    private suspend fun handleSignIn(result: GetCredentialResponse): Result<GoogleSignInProfile> {
        val credential = result.credential


        if (credential !is CustomCredential) {
            return Result.failure(Exception("Received invalid credential type"))
        }


        if (credential.type != GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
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
            }

            Result.success(
                GoogleSignInProfile(
                    displayName = displayName,
                    avatarUrl = profilePictureUri
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }


    suspend fun signOut(): Result<Unit> = withContext(Dispatchers.IO) {
        try {

            credentialManager.clearCredentialState(ClearCredentialStateRequest())
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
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
