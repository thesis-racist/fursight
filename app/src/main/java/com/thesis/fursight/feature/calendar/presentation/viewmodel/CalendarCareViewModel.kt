package com.thesis.fursight.feature.calendar.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thesis.fursight.feature.calendar.domain.model.CalendarCareDraft
import com.thesis.fursight.feature.calendar.domain.model.CalendarCareEdit
import com.thesis.fursight.feature.calendar.domain.repository.CalendarCareRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class CalendarCareViewModel(private val repository: CalendarCareRepository) : ViewModel() {
    private val _isSaving = MutableStateFlow(false)
    val isSaving = _isSaving.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage = _errorMessage.asStateFlow()

    fun schedule(draft: CalendarCareDraft, onSaved: () -> Unit) =
        run(onSaved, "Could not save this care date. Please try again.") {
            repository.scheduleCare(draft)
        }

    fun update(edit: CalendarCareEdit, onSaved: () -> Unit) =
        run(onSaved, "Could not update this care date. Please try again.") {
            repository.updateCareDate(edit)
        }

    fun remove(careId: String, recordType: String, onRemoved: () -> Unit) =
        run(onRemoved, "Could not remove this care date. Please try again.") {
            repository.removeCareDate(careId, recordType)
        }

    fun clearError() { _errorMessage.value = null }

    private fun run(onDone: () -> Unit, failureMessage: String, block: suspend () -> Result<Unit>) {
        if (_isSaving.value) return
        _isSaving.value = true
        _errorMessage.value = null
        viewModelScope.launch {
            try {
                block()
                    .onSuccess { onDone() }
                    .onFailure { _errorMessage.value = failureMessage }
            } finally {
                _isSaving.value = false
            }
        }
    }
}
