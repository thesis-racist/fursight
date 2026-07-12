package com.thesis.fursight.feature.logs.domain.model

import java.time.LocalDate

/**
 * Domain model representing a health log entry for a pet.
 * Pure Kotlin — no Android dependencies.
 *
 * @property id The unique log identifier
 * @property petId The ID of the pet this log belongs to
 * @property date The date of the log entry
 * @property type The type of log (appetite, stool, energy, etc.)
 * @property note The log note/content
 * @property createdAtMillis Timestamp when the log was created
 */
data class LogEntry(
    val id: String,
    val petId: String,
    val date: LocalDate,
    val type: LogType,
    val note: String,
    val createdAtMillis: Long = System.currentTimeMillis()
)