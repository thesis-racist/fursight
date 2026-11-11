package com.thesis.fursight.feature.logs.data.local

import com.thesis.fursight.core.model.LogEntry
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class LogMemoryStore {
    private val mutableLogs =
        MutableStateFlow<List<LogEntry>>(emptyList())

    val logs: StateFlow<List<LogEntry>> =
        mutableLogs.asStateFlow()

    fun replaceAll(entries: List<LogEntry>) {
        mutableLogs.value = entries.sortedForDisplay()
    }

    fun add(entry: LogEntry) {
        mutableLogs.update { current ->
            (current + entry).sortedForDisplay()
        }
    }

    fun upsert(entry: LogEntry) {
        mutableLogs.update { current ->
            if (current.any { it.id == entry.id }) {
                current.map { existing -> if (existing.id == entry.id) entry else existing }
                    .sortedForDisplay()
            } else {
                (current + entry).sortedForDisplay()
            }
        }
    }

    fun updateNote(
        logId: String,
        note: String
    ) {
        mutableLogs.update { current ->
            current.map { entry ->
                if (entry.id == logId) {
                    entry.copy(note = note)
                } else {
                    entry
                }
            }
        }
    }

    /** Swaps in the stored version of an edited log, keeping its place in the list. */
    fun replace(updated: LogEntry) {
        mutableLogs.update { current ->
            current.map { entry -> if (entry.id == updated.id) updated else entry }
        }
    }

    fun remove(logId: String) {
        mutableLogs.update { current ->
            current.filterNot { it.id == logId }
        }
    }

    fun clear() {
        mutableLogs.value = emptyList()
    }

    private fun List<LogEntry>.sortedForDisplay(): List<LogEntry> {
        return sortedWith(
            compareByDescending<LogEntry> { it.date }
                .thenByDescending {
                    it.createdAtMillis
                }
        )
    }
}
