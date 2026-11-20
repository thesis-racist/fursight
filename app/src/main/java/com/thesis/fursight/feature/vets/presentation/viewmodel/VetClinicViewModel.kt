package com.thesis.fursight.feature.vets.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thesis.fursight.feature.vets.domain.model.VetClinic
import com.thesis.fursight.feature.vets.domain.repository.VetClinicRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class VetClinicUiState(
    val clinics: List<VetClinic> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

class VetClinicViewModel(private val repository: VetClinicRepository) : ViewModel() {
    private val _state = MutableStateFlow(VetClinicUiState())
    val state = _state.asStateFlow()
    private var searchJob: Job? = null

    suspend fun findNearby(latitude: Double, longitude: Double, radiusMeters: Int): Result<List<VetClinic>> =
        repository.nearby(latitude, longitude, radiusMeters).map { clinics -> clinics.sortedBy { it.distanceMeters } }

    fun search(latitude: Double, longitude: Double, radiusMeters: Int) {
        searchJob?.cancel()
        _state.value = VetClinicUiState(isLoading = true)
        searchJob = viewModelScope.launch {
            findNearby(latitude, longitude, radiusMeters)
                .onSuccess { clinics ->
                    _state.value = VetClinicUiState(clinics)
                }
                .onFailure {
                    _state.value = VetClinicUiState(errorMessage =
                        "Nearby clinics could not be loaded. Check your connection and try again.")
                }
        }
    }

    fun clear() {
        searchJob?.cancel()
        searchJob = null
        _state.value = VetClinicUiState()
    }
}
