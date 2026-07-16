package com.thesis.fursight.feature.logs.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thesis.fursight.core.model.LogDraft
import com.thesis.fursight.core.model.LogEntry
import com.thesis.fursight.feature.logs.domain.repository.LogRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class LogsViewModel(
    private val logRepository: LogRepository
) : ViewModel() {
    val logs: StateFlow<List<LogEntry>> =
        logRepository.logs

    private val mutableIsLoading =
        MutableStateFlow(false)

    val isLoading: StateFlow<Boolean> =
        mutableIsLoading.asStateFlow()

    private val mutableErrorMessage =
        MutableStateFlow<String?>(null)

    val errorMessage: StateFlow<String?> =
        mutableErrorMessage.asStateFlow()

    private var operationJob: Job? = null

    fun loadLogs() {
        runOperation(
            failureMessage =
                "Could not load pet logs. " +
                    "Please check your connection."
        ) {
            logRepository.loadLogs()
                .map { Unit }
        }
    }

    fun addLog(
        draft: LogDraft,
        onSuccess: () -> Unit = {}
    ) {
        runOperation(
            failureMessage =
                "Could not save this pet log.",
            onSuccess = onSuccess
        ) {
            logRepository.addLog(draft)
                .map { Unit }
        }
    }

    fun updateLog(
        log: LogEntry,
        onSuccess: () -> Unit = {}
    ) {
        runOperation(
            failureMessage =
                "Could not update this pet log.",
            onSuccess = onSuccess
        ) {
            logRepository.updateLog(log)
                .map { Unit }
        }
    }

    fun deleteLog(
        logId: String
    ) {
        runOperation(
            failureMessage =
                "Could not delete this pet log."
        ) {
            logRepository.deleteLog(logId)
        }
    }

    fun clearErrorMessage() {
        mutableErrorMessage.value = null
    }

    fun clearLogs() {
        operationJob?.cancel()
        operationJob = null
        logRepository.clearLogs()
        mutableErrorMessage.value = null
        mutableIsLoading.value = false
    }

    private fun runOperation(
        failureMessage: String,
        onSuccess: () -> Unit = {},
        operation: suspend () -> Result<Unit>
    ) {
        if (operationJob?.isActive == true) {
            return
        }

        operationJob = viewModelScope.launch {
            mutableIsLoading.value = true
            mutableErrorMessage.value = null

            try {
                operation()
                    .onSuccess {
                        onSuccess()
                    }
                    .onFailure {
                        mutableErrorMessage.value =
                            failureMessage
                    }
            } finally {
                mutableIsLoading.value = false
                operationJob = null
            }
        }
    }
}
