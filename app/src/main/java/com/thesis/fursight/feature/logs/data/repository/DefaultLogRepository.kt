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
        return remoteDataSource
            .updateLogNote(
                logId = log.id,
                note = log.note
            )
            .onSuccess { updated ->
                memoryStore.updateNote(
                    logId = updated.id,
                    note = updated.note
                )
            }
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
