package com.thesis.fursight.feature.logs.domain.repository

import com.thesis.fursight.core.model.LogDraft
import com.thesis.fursight.core.model.LogEntry
import kotlinx.coroutines.flow.StateFlow

interface LogRepository {
    val logs: StateFlow<List<LogEntry>>

    suspend fun loadLogs(): Result<List<LogEntry>>

    suspend fun addLog(
        draft: LogDraft
    ): Result<LogEntry>

    suspend fun syncMedicalRecordLog(
        draft: LogDraft
    ): Result<LogEntry>

    suspend fun updateLog(
        log: LogEntry
    ): Result<LogEntry>

    suspend fun deleteLog(
        logId: String
    ): Result<Unit>

    fun clearLogs()
}
