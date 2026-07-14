package com.thesis.fursight.feature.logs.data.repository

import com.thesis.fursight.core.model.LogEntry
import com.thesis.fursight.core.model.LogType
import com.thesis.fursight.feature.logs.data.local.LogLocalCache
import com.thesis.fursight.feature.logs.domain.repository.LogRepository
import kotlinx.coroutines.flow.StateFlow
import java.time.LocalDate
import java.util.UUID

/**
 * Implementation of [LogRepository] backed by an in-memory cache.
 * Logs are not persisted to Supabase — they remain local-only.
 */
class DefaultLogRepository(
    private val localCache: LogLocalCache
) : LogRepository {

    override suspend fun addLog(
        petId: String,
        date: LocalDate,
        type: LogType,
        note: String,
        createdAtMillis: Long
    ) {
        val entry = LogEntry(
            id = UUID.randomUUID().toString(),
            petId = petId,
            date = date,
            type = type,
            note = note,
            createdAtMillis = createdAtMillis
        )
        localCache.addLog(entry)
    }

    override suspend fun updateLog(log: LogEntry) {
        localCache.updateLog(log)
    }

    override suspend fun deleteLog(logId: String) {
        localCache.deleteLog(logId)
    }

    override fun observeLogs(): StateFlow<List<LogEntry>> {
        return localCache.logs
    }
}