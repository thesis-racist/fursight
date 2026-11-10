package com.thesis.fursight.feature.calendar.data.remote

import com.thesis.fursight.feature.calendar.domain.model.CalendarCareDraft
import com.thesis.fursight.feature.calendar.domain.model.CalendarCareEdit
import com.thesis.fursight.feature.calendar.domain.model.PASSPORT_RECORD_TYPES
import com.thesis.fursight.feature.calendar.domain.repository.CalendarCareRepository
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.postgrest.Postgrest
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

class SupabaseCalendarCareDataSource(
    private val auth: Auth,
    private val postgrest: Postgrest
) : CalendarCareRepository {
    override suspend fun scheduleCare(draft: CalendarCareDraft): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val userId = auth.currentUserOrNull()?.id ?: error("User is not signed in")
            postgrest.from("medical_records").insert(
                CalendarCareRow(
                    id = UUID.randomUUID().toString(),
                    userId = userId,
                    petId = draft.petId,
                    recordType = if (draft.isVetVisit) "VET_VISIT" else "OTHER",
                    title = draft.title.trim(),
                    occurredOn = LocalDate.now().toString(),
                    nextDueOn = draft.dueOn.toString(),
                    nextDueTime = draft.dueTime.toString(),
                    notes = draft.notes.trim()
                )
            )
            Unit
        }
    }

    override suspend fun updateCareDate(edit: CalendarCareEdit): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val userId = auth.currentUserOrNull()?.id ?: error("User is not signed in")
            postgrest.from("medical_records").update(
                buildJsonObject {
                    edit.title?.let { put("title", it.trim()) }
                    put("next_due_on", edit.dueOn.toString())
                    put("next_due_time", edit.dueTime.toString())
                }
            ) {
                filter {
                    eq("id", edit.careId)
                    eq("user_id", userId)
                }
            }
            Unit
        }
    }

    override suspend fun removeCareDate(careId: String, recordType: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val userId = auth.currentUserOrNull()?.id ?: error("User is not signed in")
                val hasAttachments = postgrest.from("medical_record_attachments").select {
                    filter {
                        eq("medical_record_id", careId)
                        eq("user_id", userId)
                    }
                    limit(1)
                }.decodeList<AttachmentIdRow>().isNotEmpty()
                if (recordType in PASSPORT_RECORD_TYPES || hasAttachments) {
                    postgrest.from("medical_records").update(
                        buildJsonObject {
                            put("next_due_on", JsonNull)
                            put("next_due_time", JsonNull)
                        }
                    ) {
                        filter {
                            eq("id", careId)
                            eq("user_id", userId)
                        }
                    }
                } else {
                    postgrest.from("medical_records").delete {
                        filter {
                            eq("id", careId)
                            eq("user_id", userId)
                        }
                    }
                }
                Unit
            }
        }
}

@Serializable
private data class AttachmentIdRow(val id: String)

@Serializable
internal data class CalendarCareRow(
    val id: String,
    @SerialName("user_id") val userId: String,
    @SerialName("pet_id") val petId: String,
    @SerialName("record_type") val recordType: String,
    val title: String,
    @SerialName("occurred_on") val occurredOn: String,
    @SerialName("next_due_on") val nextDueOn: String,
    @SerialName("next_due_time") val nextDueTime: String,
    val notes: String
)
