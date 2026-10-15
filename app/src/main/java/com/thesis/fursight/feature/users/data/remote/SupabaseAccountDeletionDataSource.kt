package com.thesis.fursight.feature.users.data.remote

import com.thesis.fursight.BuildConfig
import io.github.jan.supabase.auth.Auth
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

class SupabaseAccountDeletionDataSource(
    private val auth: Auth,
    private val client: OkHttpClient
) {
    suspend fun deleteAccount(): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val token = auth.currentSessionOrNull()?.accessToken
                ?: return@withContext Result.failure(
                    IOException("No active session")
                )

            val request = Request.Builder()
                .url(
                    "${BuildConfig.SUPABASE_URL.trimEnd('/')}" +
                        "/functions/v1/delete-account"
                )
                .addHeader("apikey", BuildConfig.SUPABASE_ANON_KEY)
                .addHeader("Authorization", "Bearer $token")
                .post(
                    ByteArray(0).toRequestBody("application/json".toMediaType())
                )
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext Result.failure(
                        IOException("Account deletion unavailable")
                    )
                }

                Result.success(Unit)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}