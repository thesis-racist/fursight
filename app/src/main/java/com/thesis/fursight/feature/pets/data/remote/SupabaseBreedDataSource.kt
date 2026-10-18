package com.thesis.fursight.feature.pets.data.remote

import com.thesis.fursight.BuildConfig
import com.thesis.fursight.core.model.BreedWeightRange
import com.thesis.fursight.feature.pets.domain.model.BreedCatalog
import com.thesis.fursight.feature.pets.domain.repository.BreedCatalogRepository
import io.github.jan.supabase.auth.Auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
private data class BreedCatalogPayload(
    val dogs: List<String>? = null,
    val cats: List<String>? = null,
    @SerialName("dog_weight_ranges")
    val dogWeightRanges: Map<String, BreedWeightRangePayload> = emptyMap(),
    @SerialName("cat_weight_ranges")
    val catWeightRanges: Map<String, BreedWeightRangePayload> = emptyMap()
)

@Serializable
private data class BreedWeightRangePayload(
    @SerialName("minimum_kg") val minimumKg: Double,
    @SerialName("maximum_kg") val maximumKg: Double
)

class SupabaseBreedDataSource(
    private val auth: Auth,
    private val client: OkHttpClient
) : BreedCatalogRepository {

    @Volatile
    private var cachedCatalog: BreedCatalog? = null

    override suspend fun getBreedCatalog(): Result<BreedCatalog> =
        withContext(Dispatchers.IO) {
            cachedCatalog?.let { catalog -> return@withContext Result.success(catalog) }
            try {
                val token = auth.currentSessionOrNull()?.accessToken
                    ?: error("Session expired")
                val request = Request.Builder()
                    .url("${BuildConfig.SUPABASE_URL.trimEnd('/')}/functions/v1/breed-catalog")
                    .addHeader("apikey", BuildConfig.SUPABASE_ANON_KEY)
                    .addHeader("Authorization", "Bearer $token")
                    .post(EMPTY_BODY)
                    .build()
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) error("Breed catalog unavailable")
                    val catalog = parseBreedCatalog(response.body?.string().orEmpty())
                    cachedCatalog = catalog
                    Result.success(catalog)
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                Result.failure(IllegalStateException("Breed catalog unavailable"))
            }
        }

    companion object {
        private val EMPTY_BODY = ByteArray(0).toRequestBody(null)
    }
}

internal fun parseBreedCatalog(payload: String): BreedCatalog {
    val parsed = json.decodeFromString<BreedCatalogPayload>(payload)
    return BreedCatalog(
        dogs = parsed.dogs,
        cats = parsed.cats,
        dogWeightRanges = parsed.dogWeightRanges.mapValues { (_, range) ->
            BreedWeightRange(range.minimumKg, range.maximumKg)
        },
        catWeightRanges = parsed.catWeightRanges.mapValues { (_, range) ->
            BreedWeightRange(range.minimumKg, range.maximumKg)
        }
    )
}

private val json = Json { ignoreUnknownKeys = true }
