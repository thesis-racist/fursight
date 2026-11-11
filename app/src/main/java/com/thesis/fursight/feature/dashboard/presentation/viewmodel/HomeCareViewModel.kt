package com.thesis.fursight.feature.dashboard.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thesis.fursight.core.domain.ActiveConditionSummary
import com.thesis.fursight.core.domain.PetConditionsProvider
import com.thesis.fursight.feature.dashboard.domain.model.UpcomingCare
import com.thesis.fursight.feature.dashboard.domain.model.CareFollowUpUpdate
import com.thesis.fursight.feature.dashboard.domain.repository.UpcomingCareRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class HomeCareViewModel(
    private val repository: UpcomingCareRepository,
    private val conditionsProvider: PetConditionsProvider? = null
) : ViewModel() {
    private val _conditions = MutableStateFlow<Map<String, List<ActiveConditionSummary>>>(emptyMap())
    /** Active special conditions per pet, loaded when a pet profile opens. */
    val conditions: StateFlow<Map<String, List<ActiveConditionSummary>>> = _conditions.asStateFlow()

    fun loadConditions(petId: String) {
        val provider = conditionsProvider ?: return
        viewModelScope.launch {
            provider.activeConditions(petId).onSuccess { _conditions.value = _conditions.value + (petId to it) }
        }
    }

    private val _items = MutableStateFlow<List<UpcomingCare>>(emptyList())
    val items: StateFlow<List<UpcomingCare>> = _items.asStateFlow()

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _hasError = MutableStateFlow(false)
    val hasError: StateFlow<Boolean> = _hasError.asStateFlow()

    private val _isSavingFollowUp = MutableStateFlow(false)
    val isSavingFollowUp: StateFlow<Boolean> = _isSavingFollowUp.asStateFlow()

    private val _followUpError = MutableStateFlow<String?>(null)
    val followUpError: StateFlow<String?> = _followUpError.asStateFlow()

    private var refreshJob: Job? = null

    fun refresh() {
        if (refreshJob?.isActive == true) return
        _isLoading.value = true
        _hasError.value = false
        refreshJob = viewModelScope.launch {
            try {
                repository.loadUpcomingCare()
                    .onSuccess { _items.value = it }
                    .onFailure { _hasError.value = true }
            } finally {
                _isLoading.value = false
                refreshJob = null
            }
        }
    }

    fun clearUpcomingCare() {
        refreshJob?.cancel()
        refreshJob = null
        _items.value = emptyList()
        _conditions.value = emptyMap()
        _hasError.value = false
        _followUpError.value = null
        _isSavingFollowUp.value = false
        _isLoading.value = true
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
