package com.thesis.fursight.feature.pets.domain.repository

import android.net.Uri
import com.thesis.fursight.feature.pets.domain.model.HealthAttachment
import com.thesis.fursight.feature.pets.domain.model.HealthRecord
import com.thesis.fursight.feature.pets.domain.model.PetCondition

/** Health history records, their photo attachments, and a pet's special conditions. */
interface HealthPassportRepository {
    suspend fun getHealthRecords(petId: String): Result<List<HealthRecord>>
    suspend fun saveHealthRecord(record: HealthRecord, isNew: Boolean): Result<Unit>
    /** Removes the record's files first, then the record (its attachment rows cascade). */
    suspend fun deleteHealthRecord(record: HealthRecord): Result<Unit>

    /** Registers the attachment, then uploads the photo; the row is removed if the upload fails. */
    suspend fun addPhoto(record: HealthRecord, photo: Uri): Result<HealthAttachment>
    suspend fun deleteAttachment(attachment: HealthAttachment, petId: String): Result<Unit>
    /** A short-lived link to view a private attachment. */
    suspend fun attachmentUrl(attachment: HealthAttachment): Result<String>

    suspend fun getConditions(petId: String): Result<List<PetCondition>>
    suspend fun saveCondition(condition: PetCondition, isNew: Boolean): Result<Unit>
    suspend fun deleteCondition(condition: PetCondition): Result<Unit>
}
