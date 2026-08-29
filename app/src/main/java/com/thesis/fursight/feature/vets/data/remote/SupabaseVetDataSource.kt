package com.thesis.fursight.feature.vets.data.remote

import com.thesis.fursight.BuildConfig
import com.thesis.fursight.feature.vets.domain.model.VetClinic
import io.github.jan.supabase.auth.Auth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject

class SupabaseVetDataSource(
    private val auth: Auth,
    private val client: OkHttpClient
) {

    suspend fun fetchNearbyClinics(
        latitude: Double,
        longitude: Double,
        radiusMeters: Int
    ): Result<List<VetClinic>> = withContext(Dispatchers.IO) {
        val accessToken = auth.currentSessionOrNull()?.accessToken

        android.util.Log.d("VetDebug", "accessToken is null: ${accessToken == null}")

        if (accessToken == null) {
            return@withContext Result.failure(
                IllegalStateException(SESSION_EXPIRED_MESSAGE)
            )
        }

        val payload = JSONObject().apply {
            put("latitude", latitude)
            put("longitude", longitude)
            put("radiusMeters", radiusMeters)
            put("maxResults", MAX_RESULTS)
        }

        val request = Request.Builder()
            .url(
                "${BuildConfig.SUPABASE_URL.trimEnd('/')}" +
                        "/functions/v1/vet-clinic-search"
            )
            .addHeader("Content-Type", "application/json")
            .addHeader("apikey", BuildConfig.SUPABASE_ANON_KEY)
            .addHeader("Authorization", "Bearer $accessToken")
            .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
            .build()

        try {
            client.newCall(request).execute().use { response ->
                val rawBody = response.body?.string().orEmpty()

                android.util.Log.d("VetDebug", "response code: ${response.code}, body: $rawBody")

                when (response.code) {
                    401 -> return@withContext Result.failure(
                        IllegalStateException(SESSION_EXPIRED_MESSAGE)
                    )
                    429 -> return@withContext Result.failure(
                        IllegalStateException(RATE_LIMIT_MESSAGE)
                    )
                }

                if (!response.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException(GENERIC_FAILURE_MESSAGE)
                    )
                }

                val body = JSONObject(rawBody)
                val clinics = parseClinics(body.optJSONArray("clinics"))
                Result.success(clinics)
            }
        } catch (e: Exception) {
            android.util.Log.d("VetDebug", "exception: ${e::class.simpleName}: ${e.message}")
            Result.failure(IllegalStateException(GENERIC_FAILURE_MESSAGE))
        }
    }

    private fun parseClinics(array: JSONArray?): List<VetClinic> {
        if (array == null) return emptyList()

        return buildList {
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val clinic = parseClinic(obj) ?: continue
                add(clinic)
            }
        }
    }

    private fun parseClinic(obj: JSONObject): VetClinic? {
        val placeId = obj.optString("placeId").trim().ifEmpty { return null }
        val name = obj.optString("name").trim().ifEmpty { return null }
        val latitude = obj.optDouble("latitude", Double.NaN)
        val longitude = obj.optDouble("longitude", Double.NaN)
        val googleMapsUri = obj.optString("googleMapsUri").trim().ifEmpty { return null }

        if (latitude.isNaN() || longitude.isNaN()) return null

        return VetClinic(
            placeId = placeId,
            name = name,
            address = obj.optString("address").trim(),
            latitude = latitude,
            longitude = longitude,
            distanceMeters = obj.optInt("distanceMeters", 0),
            googleMapsUri = googleMapsUri,
            businessStatus = obj.optString("businessStatus").takeIf { it.isNotEmpty() }
        )
    }

    private companion object {
        val JSON_MEDIA_TYPE = "application/json".toMediaType()

        const val MAX_RESULTS = 20

        const val SESSION_EXPIRED_MESSAGE =
            "Your session expired. Please sign in again."

        const val RATE_LIMIT_MESSAGE =
            "You've reached the clinic search limit. Please try again later."

        const val GENERIC_FAILURE_MESSAGE =
            "Unable to load nearby clinics. Please try again."
    }
}