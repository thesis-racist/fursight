package com.thesis.fursight.feature.logs.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thesis.fursight.core.model.LogEntry
import com.thesis.fursight.core.model.LogType
import com.thesis.fursight.feature.logs.domain.repository.LogRepository
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate

class LogsViewModel(
    private val logRepository: LogRepository
) : ViewModel() {

    val logs: StateFlow<List<LogEntry>> =
        logRepository.observeLogs()

    fun addLog(
        petId: String,
        date: LocalDate,
        type: LogType,
        note: String,
        createdAtMillis: Long = System.currentTimeMillis()
    ) {
        viewModelScope.launch {
            logRepository.addLog(
                petId = petId,
                date = date,
                type = type,
                note = note,
                createdAtMillis = createdAtMillis
            )
        }
    }

    fun updateLog(log: LogEntry) {
        viewModelScope.launch {
            logRepository.updateLog(log)
        }
    }

    fun deleteLog(logId: String) {
        viewModelScope.launch {
            logRepository.deleteLog(logId)
        }
    }
}
