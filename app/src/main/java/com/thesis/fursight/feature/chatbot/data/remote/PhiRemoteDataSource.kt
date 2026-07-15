package com.thesis.fursight.feature.chatbot.data.remote

import com.thesis.fursight.BuildConfig
import com.thesis.fursight.core.model.LogEntry
import com.thesis.fursight.core.model.Pet
import io.github.jan.supabase.auth.Auth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject

class PhiRemoteDataSource(
    private val auth: Auth,
    private val client: OkHttpClient
) {

    suspend fun generatePetCareReply(
        selectedPets: List<Pet>,
        relatedLogs: List<LogEntry>,
        userMessage: String
    ): String = withContext(Dispatchers.IO) {
        val accessToken = auth.currentSessionOrNull()?.accessToken
            ?: return@withContext SESSION_EXPIRED_MESSAGE

        val payload = JSONObject().apply {
            put("userMessage", userMessage)
            put("selectedPets", JSONArray().apply {
                selectedPets.forEach { pet ->
                    put(JSONObject().apply {
                        put("id", pet.id)
                        put("species", pet.species.name)
                        put("name", pet.name)
                        put("breed", pet.breed)
                        put("sex", pet.sex)
                        put("birthDateMillis", pet.birthDateMillis)
                        put("weightKg", pet.weightKg ?: JSONObject.NULL)
                        put("vaccinated", pet.vaccinated)
                    })
                }
            })
            put("relatedLogs", JSONArray().apply {
                relatedLogs.take(MAX_LOGS_PER_REQUEST).forEach { log ->
                    put(JSONObject().apply {
                        put("id", log.id)
                        put("petId", log.petId)
                        put("date", log.date.toString())
                        put("type", log.type.name)
                        put("note", log.note)
                        put("createdAtMillis", log.createdAtMillis)
                    })
                }
            })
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
        const val MAX_LOGS_PER_REQUEST = 12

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
