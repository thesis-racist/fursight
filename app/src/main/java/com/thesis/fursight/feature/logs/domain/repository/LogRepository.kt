package com.thesis.fursight.feature.logs.domain.repository

import com.thesis.fursight.feature.logs.domain.model.LogEntry
import com.thesis.fursight.feature.logs.domain.model.LogType
import java.time.LocalDate

/**
 * Repository interface for health log operations.
 * Pure Kotlin — implementations reside in the data layer.
 */
interface LogRepository {
    suspend fun addLog(
        petId: String,
        date: LocalDate,
        type: LogType,
        note: String,
        createdAtMillis: Long = System.currentTimeMillis()
    )
    suspend fun updateLog(log: LogEntry)
    suspend fun deleteLog(logId: String)
    fun logsFor(date: LocalDate, petId: String?): List<LogEntry>
    fun getAllLogs(): List<LogEntry>
    fun observeLogs(): kotlinx.coroutines.flow.StateFlow<List<LogEntry>>
}