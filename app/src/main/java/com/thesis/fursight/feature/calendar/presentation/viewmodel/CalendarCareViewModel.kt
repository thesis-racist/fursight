package com.thesis.fursight.feature.calendar.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thesis.fursight.feature.calendar.domain.model.CalendarCareDraft
import com.thesis.fursight.feature.calendar.domain.repository.CalendarCareRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class CalendarCareViewModel(private val repository: CalendarCareRepository) : ViewModel() {
    private val _isSaving = MutableStateFlow(false)
    val isSaving = _isSaving.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage = _errorMessage.asStateFlow()

    fun schedule(draft: CalendarCareDraft, onSaved: () -> Unit) {
        if (_isSaving.value) return
        _isSaving.value = true
        _errorMessage.value = null
        viewModelScope.launch {
            try {
                repository.scheduleCare(draft)
                    .onSuccess { onSaved() }
                    .onFailure { _errorMessage.value = "Could not save this care date. Please try again." }
            } finally {
                _isSaving.value = false
            }
        }
    }

    fun clearError() { _errorMessage.value = null }
}
