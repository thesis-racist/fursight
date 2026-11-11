package com.thesis.fursight.feature.pets.data.remote

import android.content.Context
import android.net.Uri
import com.thesis.fursight.core.domain.ActiveConditionSummary
import com.thesis.fursight.core.domain.PetConditionsProvider
import com.thesis.fursight.core.util.encodePhotoAsJpeg
import com.thesis.fursight.feature.pets.domain.model.ConditionCategory
import com.thesis.fursight.feature.pets.domain.model.ConditionSeverity
import com.thesis.fursight.feature.pets.domain.model.HealthAttachment
import com.thesis.fursight.feature.pets.domain.model.HealthRecord
import com.thesis.fursight.feature.pets.domain.model.HealthRecordType
import com.thesis.fursight.feature.pets.domain.model.HealthStatus
import com.thesis.fursight.feature.pets.domain.model.PetCondition
import com.thesis.fursight.feature.pets.domain.repository.HealthPassportRepository
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.storage.Storage
import java.time.LocalDate
import java.util.UUID
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Care Passport health history and special conditions on Supabase. Every query is scoped to
 * the signed-in owner; RLS enforces the same. Attachments follow the project rule: register
 * the metadata row first, then upload to the exact registered path, and on removal delete the
 * Storage object before its row.
 */
class SupabaseHealthPassportDataSource(
    private val auth: Auth,
    private val postgrest: Postgrest,
    private val storage: Storage,
    private val context: Context
) : HealthPassportRepository, PetConditionsProvider {

    private fun userId(): String = auth.currentUserOrNull()?.id ?: error("User is not signed in")

    override suspend fun activeConditions(petId: String): Result<List<ActiveConditionSummary>> =
        getConditions(petId).map { conditions ->
            conditions.filter { it.isActive }.map {
                ActiveConditionSummary(
                    name = it.name,
                    isAllergy = it.category == ConditionCategory.ALLERGY,
                    isSevere = it.severity == ConditionSeverity.SEVERE,
                    avoid = it.avoid
                )
            }
        }

    override suspend fun getHealthRecords(petId: String): Result<List<HealthRecord>> = io {
        val userId = userId()
        val types = HealthRecordType.entries.map { it.dbType }
        val rows = postgrest.from("medical_records").select {
            filter {
                eq("user_id", userId)
                eq("pet_id", petId)
                isIn("record_type", types)
            }
        }.decodeList<HealthRecordRow>()
        val attachments = postgrest.from("medical_record_attachments").select {
            filter {
                eq("user_id", userId)
                eq("pet_id", petId)
            }
        }.decodeList<AttachmentRow>().groupBy { it.recordId }
        rows.mapNotNull { row -> row.toRecord(attachments[row.id].orEmpty()) }
            .sortedWith(compareByDescending<HealthRecord> { it.date }.thenBy { it.title.lowercase() })
    }

    override suspend fun saveHealthRecord(record: HealthRecord, isNew: Boolean): Result<Unit> = io {
        val userId = userId()
        val row = record.toRow(userId)
        if (isNew) {
            postgrest.from("medical_records").insert(row)
        } else {
            val updated = postgrest.from("medical_records").update(row) {
                select()
                filter {
                    eq("id", record.id)
                    eq("user_id", userId)
                    eq("pet_id", record.petId)
                }
            }.decodeList<HealthRecordRow>()
            check(updated.size == 1) { "Health record was not found." }
        }
        Unit
    }

    override suspend fun deleteHealthRecord(record: HealthRecord): Result<Unit> = io {
        val userId = userId()
        // Files first: once the record is gone, its storage paths can no longer be resolved.
        if (record.attachments.isNotEmpty()) {
            storage.from(BUCKET).delete(record.attachments.map { it.storagePath })
        }
        val deleted = postgrest.from("medical_records").delete {
            select()
            filter {
                eq("id", record.id)
                eq("user_id", userId)
                eq("pet_id", record.petId)
            }
        }.decodeList<HealthRecordRow>()
        check(deleted.size == 1) { "Health record was not found." }
        Unit
    }

    override suspend fun addPhoto(record: HealthRecord, photo: Uri): Result<HealthAttachment> = io {
        val userId = userId()
        val bytes = encodePhotoAsJpeg(context, photo, MAX_PHOTO_BYTES)
        val id = UUID.randomUUID().toString()
        val path = "$userId/${record.petId}/${record.id}/$id.jpg"
        val row = AttachmentRow(
            id = id, userId = userId, petId = record.petId, recordId = record.id,
            storagePath = path, fileName = "${record.type.label.lowercase().replace(' ', '-')}-photo.jpg",
            mimeType = "image/jpeg", sizeBytes = bytes.size.toLong()
        )
        postgrest.from("medical_record_attachments").insert(row)
        try {
            storage.from(BUCKET).upload(path, bytes) { upsert = false }
        } catch (error: Exception) {
            // Never leave a row pointing at a file that was not stored.
            runCatching {
                postgrest.from("medical_record_attachments").delete {
                    filter {
                        eq("id", id)
                        eq("user_id", userId)
                    }
                }
            }
            throw error
        }
        row.toAttachment()
    }

    override suspend fun deleteAttachment(attachment: HealthAttachment, petId: String): Result<Unit> = io {
        val userId = userId()
        storage.from(BUCKET).delete(attachment.storagePath)
        postgrest.from("medical_record_attachments").delete {
            filter {
                eq("id", attachment.id)
                eq("user_id", userId)
                eq("pet_id", petId)
            }
        }
        Unit
    }

    override suspend fun attachmentUrl(attachment: HealthAttachment): Result<String> = io {
        storage.from(BUCKET).createSignedUrl(attachment.storagePath, 10.minutes)
    }

    override suspend fun getConditions(petId: String): Result<List<PetCondition>> = io {
        val userId = userId()
        postgrest.from("pet_conditions").select {
            filter {
                eq("user_id", userId)
                eq("pet_id", petId)
            }
        }.decodeList<ConditionRow>()
            .mapNotNull { it.toCondition() }
            .sortedWith(compareByDescending<PetCondition> { it.isActive }.thenBy { it.name.lowercase() })
    }

    override suspend fun saveCondition(condition: PetCondition, isNew: Boolean): Result<Unit> = io {
        val userId = userId()
        val row = condition.toRow(userId)
        if (isNew) {
            postgrest.from("pet_conditions").insert(row)
        } else {
            val updated = postgrest.from("pet_conditions").update(row) {
                select()
                filter {
                    eq("id", condition.id)
                    eq("user_id", userId)
                }
            }.decodeList<ConditionRow>()
            check(updated.size == 1) { "Condition was not found." }
        }
        Unit
    }

    override suspend fun deleteCondition(condition: PetCondition): Result<Unit> = io {
        val userId = userId()
        postgrest.from("pet_conditions").delete {
            filter {
                eq("id", condition.id)
                eq("user_id", userId)
            }
        }
        Unit
    }

    private suspend fun <T> io(block: suspend () -> T): Result<T> =
        withContext(Dispatchers.IO) { runCatching { block() } }

    private companion object {
        const val BUCKET = "medical-records"
        const val MAX_PHOTO_BYTES = 1_900_000
    }
}

@Serializable
internal data class HealthRecordRow(
    val id: String,
    @SerialName("user_id") val userId: String,
    @SerialName("pet_id") val petId: String,
    @SerialName("record_type") val recordType: String,
    val title: String,
    @SerialName("occurred_on") val occurredOn: String,
    val status: String? = null,
    @SerialName("resolved_on") val resolvedOn: String? = null,
    @SerialName("provider_name") val providerName: String? = null,
    @SerialName("administering_veterinarian") val administeringVeterinarian: String? = null,
    @SerialName("next_due_on") val nextDueOn: String? = null,
    @SerialName("expires_on") val expiresOn: String? = null,
    val notes: String = ""
)

@Serializable
internal data class AttachmentRow(
    val id: String,
    @SerialName("user_id") val userId: String,
    @SerialName("pet_id") val petId: String,
    @SerialName("medical_record_id") val recordId: String,
    @SerialName("storage_path") val storagePath: String,
    @SerialName("original_file_name") val fileName: String,
    @SerialName("mime_type") val mimeType: String,
    @SerialName("size_bytes") val sizeBytes: Long
)

@Serializable
internal data class ConditionRow(
    val id: String,
    @SerialName("user_id") val userId: String,
    @SerialName("pet_id") val petId: String,
    val category: String,
    val name: String,
    val severity: String? = null,
    @SerialName("since_on") val sinceOn: String? = null,
    val status: String = "ACTIVE",
    val avoid: String = "",
    val notes: String = "",
    @SerialName("share_with_ai") val shareWithAi: Boolean = true
)

internal fun HealthRecordRow.toRecord(attachments: List<AttachmentRow>): HealthRecord? {
    val type = HealthRecordType.fromDb(recordType) ?: return null
    return HealthRecord(
        id = id, petId = petId, type = type, title = title, date = LocalDate.parse(occurredOn),
        status = status?.let { value -> HealthStatus.entries.firstOrNull { it.name == value } },
        resolvedOn = resolvedOn?.let(LocalDate::parse),
        clinic = providerName, veterinarian = administeringVeterinarian,
        nextDueOn = nextDueOn?.let(LocalDate::parse), endsOn = expiresOn?.let(LocalDate::parse),
        notes = notes, attachments = attachments.map { it.toAttachment() }
    )
}

internal fun HealthRecord.toRow(userId: String) = HealthRecordRow(
    id = id, userId = userId, petId = petId, recordType = type.dbType, title = title.trim(),
    occurredOn = date.toString(),
    status = if (type.hasStatus) (status ?: HealthStatus.ONGOING).name else null,
    resolvedOn = resolvedOn?.takeIf { status == HealthStatus.RESOLVED }?.toString(),
    providerName = clinic?.trim()?.ifBlank { null },
    administeringVeterinarian = veterinarian?.trim()?.ifBlank { null },
    nextDueOn = nextDueOn?.takeIf { type == HealthRecordType.CHECKUP }?.toString(),
    expiresOn = endsOn?.takeIf { type == HealthRecordType.MEDICATION }?.toString(),
    notes = notes.trim()
)

internal fun AttachmentRow.toAttachment() =
    HealthAttachment(id = id, recordId = recordId, storagePath = storagePath, fileName = fileName, mimeType = mimeType)

internal fun ConditionRow.toCondition(): PetCondition? {
    val category = ConditionCategory.entries.firstOrNull { it.name == category } ?: return null
    return PetCondition(
        id = id, petId = petId, category = category, name = name,
        severity = severity?.let { value -> ConditionSeverity.entries.firstOrNull { it.name == value } },
        sinceOn = sinceOn?.let(LocalDate::parse), isActive = status == "ACTIVE",
        avoid = avoid, notes = notes, shareWithAi = shareWithAi
    )
}

internal fun PetCondition.toRow(userId: String) = ConditionRow(
    id = id, userId = userId, petId = petId, category = category.name, name = name.trim(),
    severity = severity?.name, sinceOn = sinceOn?.toString(),
    status = if (isActive) "ACTIVE" else "RESOLVED",
    avoid = avoid.trim(), notes = notes.trim(), shareWithAi = shareWithAi
)
