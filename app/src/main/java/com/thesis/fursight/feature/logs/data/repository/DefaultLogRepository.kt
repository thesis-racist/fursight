package com.thesis.fursight.feature.logs.data.repository

import com.thesis.fursight.core.model.LogDraft
import com.thesis.fursight.core.model.LogEntry
import com.thesis.fursight.feature.logs.data.local.LogMemoryStore
import com.thesis.fursight.feature.logs.data.remote.SupabaseLogDataSource
import com.thesis.fursight.feature.logs.domain.repository.LogRepository
import kotlinx.coroutines.flow.StateFlow

class DefaultLogRepository(
    private val remoteDataSource: SupabaseLogDataSource,
    private val memoryStore: LogMemoryStore
) : LogRepository {
    override val logs: StateFlow<List<LogEntry>> =
        memoryStore.logs

    override suspend fun loadLogs():
        Result<List<LogEntry>> {
        return remoteDataSource
            .getLogsForCurrentUser()
            .onSuccess(memoryStore::replaceAll)
    }

    override suspend fun addLog(
        draft: LogDraft
    ): Result<LogEntry> {
        return remoteDataSource
            .createLog(draft)
            .onSuccess(memoryStore::add)
    }

    override suspend fun syncMedicalRecordLog(
        draft: LogDraft
    ): Result<LogEntry> {
        return remoteDataSource
            .syncMedicalRecordLog(draft)
            .onSuccess(memoryStore::upsert)
    }

    override suspend fun updateLog(
        log: LogEntry
    ): Result<LogEntry> {
        // Saves the value and the note together, then replaces the projected entry with the
        // stored row so every screen (scores, colours, timeline) recalculates from it.
        return remoteDataSource
            .updateLogValue(
                logId = log.id,
                categoryCode = log.categoryCode,
                numericValue = log.numericValue,
                note = log.note
            )
            .onSuccess { updated -> memoryStore.replace(updated) }
    }

    override suspend fun deleteLog(
        logId: String
    ): Result<Unit> {
        return remoteDataSource
            .deleteLog(logId)
            .onSuccess {
                memoryStore.remove(logId)
            }
    }

    override fun clearLogs() {
        memoryStore.clear()
    }
}
