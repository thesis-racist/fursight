package com.thesis.fursight.feature.dashboard.data.remote

import com.thesis.fursight.feature.dashboard.domain.model.UpcomingCare
import com.thesis.fursight.feature.dashboard.domain.model.CareFollowUpUpdate
import com.thesis.fursight.feature.dashboard.domain.repository.UpcomingCareRepository
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.postgrest.Postgrest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.time.LocalDate
import java.time.LocalTime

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
                        val dueTime = row.nextDueTime?.let { time ->
                            runCatching { LocalTime.parse(time) }.getOrNull()
                        }
                        UpcomingCare(row.id, row.petId, row.title, row.recordType, it, row.notes, dueTime)
                    }
                }
                .sortedWith(compareBy<UpcomingCare> { it.dueOn }
                    .thenBy { it.dueTime ?: LocalTime.MAX }.thenBy { it.title })
        }
    }

    override suspend fun recordFollowUp(update: CareFollowUpUpdate): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            check(auth.currentUserOrNull() != null) { "User is not signed in" }
            postgrest.rpc(
                function = "record_scheduled_care_outcome",
                parameters = buildJsonObject {
                    put("p_record_id", update.careId)
                    put("p_action", update.action.name)
                    put("p_outcome", update.outcome.trim())
                    put("p_expected_due_on", update.scheduledDueOn.toString())
                    put("p_logged_on", update.loggedOn.toString())
                    put("p_next_due_on", update.nextDueOn?.toString())
                }
            )
            Result.success(Unit)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            Result.failure(error)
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
    @SerialName("next_due_time") val nextDueTime: String? = null,
    val notes: String = "",
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null
)
