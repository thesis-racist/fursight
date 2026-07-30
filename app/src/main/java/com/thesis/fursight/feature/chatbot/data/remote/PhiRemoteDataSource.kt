package com.thesis.fursight.feature.chatbot.data.remote

import com.thesis.fursight.BuildConfig
import io.github.jan.supabase.auth.Auth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject

class PhiRemoteDataSource(
    private val auth: Auth,
    private val client: OkHttpClient
) {

    suspend fun generatePetCareReply(
        selectedPetIds: List<String>,
        userMessage: String
    ): String = withContext(Dispatchers.IO) {
        val accessToken = auth.currentSessionOrNull()?.accessToken
            ?: return@withContext SESSION_EXPIRED_MESSAGE

        val payload = JSONObject().apply {
            put("userMessage", userMessage)
            put("selectedPetIds", selectedPetIds)
            put("persistHistory", false)
        }

        val request = Request.Builder()
            .url(
                "${BuildConfig.SUPABASE_URL.trimEnd('/')}" +
                    "/functions/v1/pet-care-chat"
            )
            .addHeader("Content-Type", "application/json")
            .addHeader("apikey", BuildConfig.SUPABASE_ANON_KEY)
            .addHeader("Authorization", "Bearer $accessToken")
            .post(
                payload.toString()
                    .toRequestBody(JSON_MEDIA_TYPE)
            )
            .build()

        try {
            client.newCall(request).execute().use { response ->
                val rawBody = response.body?.string().orEmpty()

                when (response.code) {
                    401 -> return@withContext SESSION_EXPIRED_MESSAGE
                    429 -> return@withContext RATE_LIMIT_MESSAGE
                }

                if (!response.isSuccessful) {
                    return@withContext GENERIC_FAILURE_MESSAGE
                }

                JSONObject(rawBody)
                    .optString("reply")
                    .trim()
                    .ifBlank { GENERIC_FAILURE_MESSAGE }
            }
        } catch (_: Exception) {
            GENERIC_FAILURE_MESSAGE
        }
    }

    private companion object {
        val JSON_MEDIA_TYPE =
            "application/json".toMediaType()

        const val SESSION_EXPIRED_MESSAGE =
            "Your session expired. Please sign in again."

        const val RATE_LIMIT_MESSAGE =
            "You've reached the AI request limit. Please try again later."

        const val GENERIC_FAILURE_MESSAGE =
            "Sorry, I couldn't generate a response right now. Please try again."
    }
}