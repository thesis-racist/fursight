package com.thesis.fursight.feature.logs.data.local

import com.thesis.fursight.core.model.LogEntry
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * In-memory local cache for health log entries.
 * Refactored from the legacy Repository.kt — logs are stored only in memory
 * and not synced to Supabase (per project requirements).
 */
class LogLocalCache {

    private val _logs = MutableStateFlow<List<LogEntry>>(emptyList())
    val logs: StateFlow<List<LogEntry>> = _logs.asStateFlow()

    fun addLog(entry: LogEntry) {
        val stampedEntry = entry.copy(
            createdAtMillis = if (entry.createdAtMillis <= 0L) System.currentTimeMillis() else entry.createdAtMillis
        )
        _logs.update { it + stampedEntry }
    }

    fun updateLog(updatedLog: LogEntry) {
        _logs.update { logs ->
            logs.map { if (it.id == updatedLog.id) updatedLog else it }
        }
    }

    fun deleteLog(logId: String) {
        _logs.update { logs ->
            logs.filterNot { it.id == logId }
        }
    }

}