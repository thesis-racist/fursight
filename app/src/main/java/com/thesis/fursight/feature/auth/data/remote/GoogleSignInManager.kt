package com.thesis.fursight.feature.auth.data.remote

import android.content.Context
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.GetCredentialResponse
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.thesis.fursight.BuildConfig
import com.thesis.fursight.core.network.SupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.providers.Google
import io.github.jan.supabase.auth.providers.builtin.IDToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Data class containing Google Sign-In result information.
 *
 * This holds the user's Google profile data obtained during sign-in,
 * which is used to populate the user profile in the app.
 *
 * @property idToken The Google ID token for Supabase authentication
 * @property displayName The user's Google account display name
 * @property profilePictureUri The URL to the user's Google profile photo
 */
data class GoogleSignInResult(
    val idToken: String,
    val displayName: String?,
    val profilePictureUri: String?
)

/**
 * Manager class that handles Google Sign-In using Android Credential Manager.
 *
 * This class encapsulates the Google Sign-In flow for native Android apps:
 * 1. Creates a credential request using Google's GetGoogleIdOption
 * 2. Uses CredentialManager to display the account picker and obtain ID token
 * 3. Exchanges the Google ID token for a Supabase session using signInWithIdToken
 *
 * @param context The application context for creating the CredentialManager instance
 * @param auth The Supabase Auth instance for performing the token exchange
 */
class GoogleSignInManager(
    private val context: Context,
    private val auth: Auth = SupabaseClient.auth
) {

    /**
     * The CredentialManager instance used for Google Sign-In operations.
     * Initialized lazily with the application context.
     */
    private val credentialManager = CredentialManager.create(context)

    /**
     * Initiates the Google Sign-In flow and exchanges the obtained ID token for a Supabase session.
     *
     * This method:
     * 1. Constructs a credential request with Google ID option
     * 2. Shows the Google account picker to the user
     * 3. Extracts the ID token and profile data from the credential response
     * 4. Calls Supabase signInWithIdToken to authenticate the user
     *
     * @return Result containing GoogleSignInResult on success, or an exception on failure
     */
    suspend fun signIn(): Result<GoogleSignInResult> = withContext(Dispatchers.IO) {
        try {
            // Create the Google ID option for the credential request
            val googleIdOption = GetGoogleIdOption.Builder()
                .setServerClientId(BuildConfig.GOOGLE_WEB_CLIENT_ID)
                .setFilterByAuthorizedAccounts(false) // Allow any Google account
                .setAutoSelectEnabled(false) // Always show account picker
                .build()

            // Build the credential request
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()

            // Request credentials from the user (shows account picker)
            val result = credentialManager.getCredential(context, request)

            // Process the credential response and sign in with Supabase
            handleSignIn(result)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Handles the credential response from CredentialManager.
     *
     * Extracts the Google ID token and profile data, then exchanges it with Supabase for a user session.
     * The ID token is a JSON Web Token (JWT) that contains the user's Google identity.
     *
     * @param result The GetCredentialResponse from CredentialManager
     * @return Result containing GoogleSignInResult on success, or an exception on failure
     */
    private suspend fun handleSignIn(result: GetCredentialResponse): Result<GoogleSignInResult> {
        val credential = result.credential

        // Verify we received a custom credential (Google ID token)
        if (credential !is CustomCredential) {
            return Result.failure(Exception("Received invalid credential type"))
        }

        // Verify the credential type is Google ID token
        if (credential.type != GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
            return Result.failure(Exception("Received invalid credential type: ${credential.type}"))
        }

        return try {
            // Parse the Google ID token credential
            val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
            val idToken = googleIdTokenCredential.idToken
            val displayName = googleIdTokenCredential.displayName
            val profilePictureUri = googleIdTokenCredential.profilePictureUri?.toString()

            // Exchange the Google ID token for a Supabase session
            auth.signInWith(IDToken) {
                this.idToken = idToken
                provider = Google
            }

            Result.success(
                GoogleSignInResult(
                    idToken = idToken,
                    displayName = displayName,
                    profilePictureUri = profilePictureUri
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Signs out the current Google user and clears the credential state.
     *
     * This should be called when the user logs out to ensure the Google account
     * is no longer associated with this app session.
     *
     * @return Result indicating success or failure of the sign-out operation
     */
    suspend fun signOut(): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            // Clear the credential state to disassociate the Google account
            credentialManager.clearCredentialState(ClearCredentialStateRequest())
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
