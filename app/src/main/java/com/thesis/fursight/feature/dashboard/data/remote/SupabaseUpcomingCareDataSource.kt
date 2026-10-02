package com.thesis.fursight.feature.dashboard.data.remote

import com.thesis.fursight.feature.dashboard.domain.model.UpcomingCare
import com.thesis.fursight.feature.dashboard.domain.repository.UpcomingCareRepository
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.postgrest.Postgrest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.time.LocalDate

class SupabaseUpcomingCareDataSource(
    private val auth: Auth,
    private val postgrest: Postgrest
) : UpcomingCareRepository {
    override suspend fun loadUpcomingCare(): Result<List<UpcomingCare>> = withContext(Dispatchers.IO) {
        runCatching {
            val userId = auth.currentUserOrNull()?.id ?: error("User is not signed in")
            postgrest.from("medical_records").select {
                filter { eq("user_id", userId) }
            }.decodeList<CareRecordRow>()
                .mapNotNull { row ->
                    val due = row.nextDueOn?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
                    due?.let {
                        UpcomingCare(row.id, row.petId, row.title, row.recordType, it)
                    }
                }
                .sortedWith(compareBy<UpcomingCare> { it.dueOn }.thenBy { it.title })
        }
    }
}

@Serializable
private data class CareRecordRow(
    val id: String,
    @SerialName("user_id") val userId: String,
    @SerialName("pet_id") val petId: String,
    @SerialName("record_type") val recordType: String,
    val title: String,
    @SerialName("occurred_on") val occurredOn: String,
    @SerialName("provider_name") val providerName: String? = null,
    @SerialName("next_due_on") val nextDueOn: String? = null,
    val notes: String = "",
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null
)
