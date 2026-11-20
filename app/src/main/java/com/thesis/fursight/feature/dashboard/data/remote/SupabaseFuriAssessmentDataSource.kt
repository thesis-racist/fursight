package com.thesis.fursight.feature.dashboard.data.remote

import com.thesis.fursight.BuildConfig
import com.thesis.fursight.core.model.LogType
import com.thesis.fursight.feature.dashboard.domain.model.FuriAssessment
import com.thesis.fursight.feature.dashboard.domain.model.FuriPetStatus
import com.thesis.fursight.feature.dashboard.domain.repository.FuriAssessmentLimitReached
import com.thesis.fursight.feature.dashboard.domain.repository.FuriAssessmentRepository
import io.github.jan.supabase.auth.Auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runInterruptible
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.time.LocalDate

internal class SupabaseFuriAssessmentDataSource(
    private val auth: Auth,
    private val client: OkHttpClient
) : FuriAssessmentRepository {
    override suspend fun assess(petId: String, today: LocalDate, automatic: Boolean): Result<FuriAssessment> = try {
        val session = checkNotNull(auth.currentSessionOrNull())
        val payload = JSONObject()
            .put("selectedPetIds", JSONArray(listOf(petId)))
            .put("localDate", today.toString())
        val endpoint = if (automatic) "assessment/automatic" else "assessment"
        val request = Request.Builder()
            .url("${BuildConfig.SUPABASE_URL.trimEnd('/')}/functions/v1/pet-care-chat/$endpoint")
            .header("Authorization", "Bearer ${session.accessToken}")
            .header("apikey", BuildConfig.SUPABASE_ANON_KEY)
            .post(payload.toString().toRequestBody("application/json".toMediaType()))
            .build()
        Result.success(runInterruptible(Dispatchers.IO) {
            client.newCall(request).execute().use { response ->
                if (response.code == 429) throw FuriAssessmentLimitReached()
                if (!response.isSuccessful) throw IOException("Assessment unavailable")
                val payload = JSONObject(response.body?.string().orEmpty())
                val row = payload.getJSONObject("assessment")
                FuriAssessment(
                    status = FuriPetStatus.valueOf(row.getString("status")),
                    observation = row.assessmentText("observation"),
                    nextStep = row.assessmentText("nextStep"),
                    evidence = (row.opt("evidence") as? String)?.trim()?.takeIf { it.length in 1..320 },
                    isFallback = row.optBoolean("fallback") || payload.optBoolean("fallback"),
                    nextCheck = when (row.optString("nextCheck")) {
                        "APPETITE" -> LogType.APPETITE
                        "STOOL" -> LogType.STOOL
                        "ENERGY" -> LogType.ENERGY
                        else -> null
                    }
                )
            }
        })
    } catch (error: CancellationException) {
        throw error
    } catch (error: Exception) {
        Result.failure(error)
    }

    private fun JSONObject.assessmentText(key: String): String =
        (get(key) as? String)?.trim()?.takeIf { it.length in 1..320 }
            ?: error("Invalid assessment")
}
