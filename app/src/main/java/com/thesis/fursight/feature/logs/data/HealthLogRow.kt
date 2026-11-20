package com.thesis.fursight.feature.logs.data

import com.thesis.fursight.core.model.LogDraft
import com.thesis.fursight.core.model.LogEntry
import com.thesis.fursight.core.model.LogType
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.OffsetDateTime

@Serializable
internal data class HealthLogRow(
    val id: String,
    @SerialName("user_id")
    val userId: String,
    @SerialName("pet_id")
    val petId: String,
    @SerialName("logged_on")
    val loggedOn: String,
    @SerialName("log_type")
    val logType: String,
    @SerialName("category_code")
    val categoryCode: String? = null,
    @SerialName("numeric_value")
    val numericValue: Double? = null,
    val unit: String? = null,
    val note: String = "",
    @SerialName("responds_to_log_id")
    val respondsToLogId: String? = null,
    @SerialName("medical_record_id")
    val medicalRecordId: String? = null,
    @SerialName("created_at")
    val createdAt: String,
    @SerialName("updated_at")
    val updatedAt: String,
    @SerialName("logged_at_time")
    val loggedAtTime: String? = null,
    @SerialName("furi_intervention_id")
    val furiInterventionId: String? = null
)

@Serializable
internal data class HealthLogInsertRow(
    val id: String,
    @SerialName("user_id")
    val userId: String,
    @SerialName("pet_id")
    val petId: String,
    @SerialName("logged_on")
    val loggedOn: String,
    @SerialName("log_type")
    val logType: String,
    @SerialName("category_code")
    val categoryCode: String? = null,
    @SerialName("numeric_value")
    val numericValue: Double? = null,
    val unit: String? = null,
    val note: String,
    @SerialName("responds_to_log_id")
    val respondsToLogId: String? = null,
    @SerialName("medical_record_id")
    val medicalRecordId: String? = null,
    @SerialName("logged_at_time")
    val loggedAtTime: String? = null,
    @SerialName("furi_intervention_id")
    val furiInterventionId: String? = null
)

internal fun HealthLogRow.toLogEntry(): LogEntry {
    return LogEntry(
        id = id,
        petId = petId,
        date = LocalDate.parse(loggedOn),
        loggedAtTime = loggedAtTime?.let(LocalTime::parse),
        type = LogType.valueOf(logType),
        categoryCode = categoryCode,
        numericValue = numericValue,
        unit = unit,
        note = note,
        createdAtMillis = createdAt.toEpochMillis(),
        respondsToLogId = respondsToLogId,
        medicalRecordId = medicalRecordId,
        furiInterventionId = furiInterventionId
    )
}

internal fun LogDraft.toInsertRow(
    id: String,
    userId: String
): HealthLogInsertRow {
    return HealthLogInsertRow(
        id = id,
        userId = userId,
        petId = petId,
        loggedOn = date.toString(),
        loggedAtTime = loggedAtTime?.toString(),
        logType = type.name,
        categoryCode = categoryCode,
        numericValue = numericValue,
        unit = unit,
        note = note.trim(),
        respondsToLogId = respondsToLogId,
        medicalRecordId = medicalRecordId,
        furiInterventionId = furiInterventionId
    )
}

private fun String.toEpochMillis(): Long {
    return runCatching {
        Instant.parse(this).toEpochMilli()
    }.getOrElse {
        OffsetDateTime.parse(this)
            .toInstant()
            .toEpochMilli()
    }
}
