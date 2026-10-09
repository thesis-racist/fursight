package com.thesis.fursight.feature.dashboard.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thesis.fursight.feature.dashboard.domain.model.UpcomingCare
import com.thesis.fursight.feature.dashboard.domain.model.CareFollowUpUpdate
import com.thesis.fursight.feature.dashboard.domain.repository.UpcomingCareRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class HomeCareViewModel(private val repository: UpcomingCareRepository) : ViewModel() {
    private val _items = MutableStateFlow<List<UpcomingCare>>(emptyList())
    val items: StateFlow<List<UpcomingCare>> = _items.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _hasError = MutableStateFlow(false)
    val hasError: StateFlow<Boolean> = _hasError.asStateFlow()

    private val _isSavingFollowUp = MutableStateFlow(false)
    val isSavingFollowUp: StateFlow<Boolean> = _isSavingFollowUp.asStateFlow()

    private val _followUpError = MutableStateFlow<String?>(null)
    val followUpError: StateFlow<String?> = _followUpError.asStateFlow()

    fun refresh() {
        if (_isLoading.value) return
        _isLoading.value = true
        _hasError.value = false
        viewModelScope.launch {
            try {
                repository.loadUpcomingCare()
                    .onSuccess { _items.value = it }
                    .onFailure { _hasError.value = true }
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun clearFollowUpError() {
        _followUpError.value = null
    }

    fun recordFollowUp(update: CareFollowUpUpdate, onSaved: () -> Unit) {
        if (_isSavingFollowUp.value) return
        _isSavingFollowUp.value = true
        _followUpError.value = null
        viewModelScope.launch {
            try {
                repository.recordFollowUp(update)
                    .onSuccess {
                        refresh()
                        onSaved()
                    }
                    .onFailure {
                        _followUpError.value = "Could not save this care update. Please try again."
                    }
            } finally {
                _isSavingFollowUp.value = false
            }
        }
    }
}
