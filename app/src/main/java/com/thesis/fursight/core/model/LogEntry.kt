package com.thesis.fursight.core.model

import java.time.LocalDate

data class LogEntry(
    val id: String,
    val petId: String,
    val date: LocalDate,
    val type: LogType,
    val categoryCode: String? = null,
    val numericValue: Double? = null,
    val unit: String? = null,
    val note: String,
    val createdAtMillis: Long,
    val respondsToLogId: String? = null,
    val medicalRecordId: String? = null
)
