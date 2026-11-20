package com.thesis.fursight.feature.logs.data.repository

import com.thesis.fursight.core.model.LogDraft
import com.thesis.fursight.core.model.LogEntry
import com.thesis.fursight.feature.logs.data.local.LogMemoryStore
import com.thesis.fursight.feature.logs.data.remote.SupabaseLogDataSource
import com.thesis.fursight.feature.logs.domain.repository.LogRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.StateFlow

class DefaultLogRepository(
    private val remoteDataSource: SupabaseLogDataSource,
    private val memoryStore: LogMemoryStore
) : LogRepository {
    override val logs: StateFlow<List<LogEntry>> =
        memoryStore.logs

    private val projectionLock = Any()
    private var sessionGeneration = 0L
    private var projectionRevision = 0L

    override suspend fun loadLogs(): Result<List<LogEntry>> {
        val generation = synchronized(projectionLock) { sessionGeneration }
        while (true) {
            currentCoroutineContext().ensureActive()
            val revision = synchronized(projectionLock) {
                checkSession(generation)
                projectionRevision
            }
            val result = remoteDataSource.getLogsForCurrentUser()
            currentCoroutineContext().ensureActive()
            val completed = synchronized(projectionLock) {
                checkSession(generation)
                when {
                    result.isFailure -> true
                    revision != projectionRevision -> false
                    else -> {
                        memoryStore.replaceAll(result.getOrThrow())
                        projectionRevision++
                        true
                    }
                }
            }
            // Read again if a newer projection was applied while this snapshot was in flight.
            if (completed) return result
        }
    }

    override suspend fun addLog(draft: LogDraft): Result<LogEntry> =
        writeLog(memoryStore::upsert) { remoteDataSource.createLog(draft) }

    override suspend fun syncMedicalRecordLog(draft: LogDraft): Result<LogEntry> =
        writeLog(memoryStore::upsert) { remoteDataSource.syncMedicalRecordLog(draft) }

    override suspend fun updateLog(log: LogEntry): Result<LogEntry> =
        writeLog(memoryStore::replace) {
            remoteDataSource.updateLogValue(
                logId = log.id,
                categoryCode = log.categoryCode,
                numericValue = log.numericValue,
                note = log.note
            )
        }

    override suspend fun deleteLog(logId: String): Result<Unit> =
        writeLog({ memoryStore.remove(logId) }) { remoteDataSource.deleteLog(logId) }

    override fun clearLogs() {
        synchronized(projectionLock) {
            sessionGeneration++
            memoryStore.clear()
        }
    }

    private suspend fun <T> writeLog(
        updateProjection: (T) -> Unit,
        write: suspend () -> Result<T>
    ): Result<T> {
        currentCoroutineContext().ensureActive()
        val generation = synchronized(projectionLock) { sessionGeneration }
        val result = write()
        currentCoroutineContext().ensureActive()
        return synchronized(projectionLock) {
            checkSession(generation)
            result.onSuccess { saved ->
                updateProjection(saved)
                projectionRevision++
            }
        }
    }

    private fun checkSession(generation: Long) {
        if (generation != sessionGeneration) throw CancellationException("Log session changed")
    }
}
