package com.thesis.fursight.feature.logs.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thesis.fursight.core.model.LogDraft
import com.thesis.fursight.core.model.LogEntry
import com.thesis.fursight.feature.logs.domain.repository.LogRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class LogsViewModel(
    private val logRepository: LogRepository,
) : ViewModel() {
    val logs: StateFlow<List<LogEntry>> =
        logRepository.logs

    private val mutableIsListLoading =
        MutableStateFlow(true)

    val isListLoading: StateFlow<Boolean> =
        mutableIsListLoading.asStateFlow()

    private val mutableIsSaving =
        MutableStateFlow(false)

    val isSaving: StateFlow<Boolean> =
        mutableIsSaving.asStateFlow()

    val isLoading: StateFlow<Boolean> =
        combine(mutableIsListLoading, mutableIsSaving) { listLoading, saving ->
            listLoading || saving
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = true,
        )

    private val mutableErrorMessage =
        MutableStateFlow<String?>(null)

    val errorMessage: StateFlow<String?> =
        mutableErrorMessage.asStateFlow()

    private var loadJob: Job? = null
    private var saveJob: Job? = null

    fun loadLogs(forceRefresh: Boolean = false) {
        if (loadJob?.isActive == true && !forceRefresh) return
        if (forceRefresh) {
            loadJob?.cancel()
            loadJob = null
        }
        mutableIsListLoading.value = true
        mutableErrorMessage.value = null
        loadJob = viewModelScope.launch {
            try {
                logRepository.loadLogs()
                    .onFailure {
                        mutableErrorMessage.value =
                            "Could not load pet logs. " +
                                "Please check your connection."
                    }
            } finally {
                mutableIsListLoading.value = false
                loadJob = null
            }
        }
    }

    fun addLog(
        draft: LogDraft,
        onSuccess: () -> Unit = {}
    ) {
        runSaveOperation(
            failureMessage =
                "Could not save this pet log.",
            onSuccess = onSuccess
        ) {
            logRepository.addLog(draft)
                .map { Unit }
        }
    }

    fun syncMedicalRecordLog(
        draft: LogDraft,
        onSuccess: () -> Unit = {}
    ) {
        if (draft.medicalRecordId == null) {
            mutableErrorMessage.value = "Could not sync this care passport log."
            return
        }
        runSaveOperation(
            failureMessage = "Could not sync this care passport log.",
            onSuccess = onSuccess
        ) {
            logRepository.syncMedicalRecordLog(draft)
                .map { Unit }
        }
    }

    fun updateLog(
        log: LogEntry,
        onSuccess: () -> Unit = {}
    ) {
        runSaveOperation(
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
        runSaveOperation(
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
        loadJob?.cancel()
        loadJob = null
        saveJob?.cancel()
        saveJob = null
        logRepository.clearLogs()
        mutableErrorMessage.value = null
        mutableIsListLoading.value = true
        mutableIsSaving.value = false
    }

    private fun runSaveOperation(
        failureMessage: String,
        onSuccess: () -> Unit = {},
        operation: suspend () -> Result<Unit>
    ) {
        if (saveJob?.isActive == true) {
            return
        }

        mutableIsSaving.value = true
        mutableErrorMessage.value = null

        saveJob = viewModelScope.launch {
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
                mutableIsSaving.value = false
                saveJob = null
            }
        }
    }
}
