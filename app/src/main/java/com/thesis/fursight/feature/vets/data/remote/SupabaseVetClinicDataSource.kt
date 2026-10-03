package com.thesis.fursight.feature.vets.data.remote

import com.thesis.fursight.BuildConfig
import com.thesis.fursight.feature.vets.domain.model.VetClinic
import com.thesis.fursight.feature.vets.domain.repository.VetClinicRepository
import io.github.jan.supabase.auth.Auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject

class SupabaseVetClinicDataSource(
    private val auth: Auth,
    private val client: OkHttpClient
) : VetClinicRepository {
    override suspend fun nearby(
        latitude: Double,
        longitude: Double,
        radiusMeters: Int
    ): Result<List<VetClinic>> = withContext(Dispatchers.IO) {
        try {
            require(latitude.isFinite() && latitude in -90.0..90.0)
            require(longitude.isFinite() && longitude in -180.0..180.0)
            require(radiusMeters in 500..20_000)
            val token = auth.currentSessionOrNull()?.accessToken
                ?: error("Session expired")
            val body = JSONObject().apply {
                put("latitude", latitude)
                put("longitude", longitude)
                put("radiusMeters", radiusMeters)
                put("maxResults", 20)
            }.toString().toRequestBody("application/json".toMediaType())
            val request = Request.Builder()
                .url("${BuildConfig.SUPABASE_URL.trimEnd('/')}/functions/v1/vet-clinic-search")
                .addHeader("apikey", BuildConfig.SUPABASE_ANON_KEY)
                .addHeader("Authorization", "Bearer $token")
                .post(body)
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) error("Clinic search unavailable")
                val payload = JSONObject(response.body?.string().orEmpty())
                check(payload.optString("source") in setOf("Geoapify", "Geoapify / OpenStreetMap")) {
                    "Geoapify clinic search is not deployed"
                }
                val rows = payload.getJSONArray("clinics")
                Result.success((0 until rows.length()).map { index ->
                    val row = rows.getJSONObject(index)
                    VetClinic(
                        placeId = row.getString("placeId"),
                        name = row.getString("name"),
                        address = row.optString("address"),
                        latitude = row.getDouble("latitude"),
                        longitude = row.getDouble("longitude"),
                        distanceMeters = row.getDouble("distanceMeters").toInt()
                    )
                })
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            Result.failure(IllegalStateException("Clinic search unavailable"))
        }
    }
}
