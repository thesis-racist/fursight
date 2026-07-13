package com.thesis.fursight.feature.dashboard.presentation.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thesis.fursight.feature.dashboard.presentation.state.HomeUiState
import com.thesis.fursight.feature.logs.domain.model.LogEntry
import com.thesis.fursight.feature.logs.domain.model.LogType
import com.thesis.fursight.feature.logs.domain.repository.LogRepository
import com.thesis.fursight.feature.pets.data.local.PetLocalCache
import com.thesis.fursight.feature.pets.data.repository.DefaultPetRepository
import com.thesis.fursight.feature.pets.domain.model.Pet
import com.thesis.fursight.feature.pets.domain.repository.PetRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import java.time.LocalDate

/**
 * ViewModel for the home/dashboard screen.
 * Uses domain-layer repositories and local caches.
 */
class HomeViewModel(
    private val petRepository: PetRepository,
    private val logRepository: LogRepository,
    private val petLocalCache: PetLocalCache
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    init {
        // Combine local cache flows for reactive UI
        viewModelScope.launch {
            combine(
                petLocalCache.pets,
                petLocalCache.selectedPetId,
                logRepository.observeLogs()
            ) { pets, selectedPetId, logs ->
                HomeUiState(
                    pets = pets,
                    logs = logs,
                    selectedPetId = selectedPetId,
                    isLoading = _isLoading.value,
                    errorMessage = _errorMessage.value
                )
            }.collect { state ->
                _uiState.value = state
            }
        }
    }

    fun loadPets() {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null

            val result = petRepository.getPetsForCurrentUser()
            result.onSuccess { pets ->
                petLocalCache.setPets(pets)
            }.onFailure {
                _errorMessage.value = "Failed to load pets. Please check your internet connection."
            }

            _isLoading.value = false
        }
    }

    fun addPet(pet: Pet, imageUri: Uri? = null, context: Context? = null) {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null

            val result = if (imageUri != null && context != null) {
                (petRepository as? DefaultPetRepository)
                    ?.createPetWithImage(
                        pet = pet,
                        imageUri = imageUri,
                        context = context
                    )
                    ?: petRepository.createPet(pet)
            } else {
                petRepository.createPet(pet)
            }

            result.onFailure {
                _errorMessage.value = "Failed to add pet. Please check your internet connection."
            }

            _isLoading.value = false
        }
    }

    fun updatePet(pet: Pet) {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null

            val result = petRepository.updatePet(pet)
            result.onSuccess {
                petLocalCache.updatePet(pet)
            }.onFailure {
                _errorMessage.value = "Failed to update pet."
            }

            _isLoading.value = false
        }
    }

    fun deletePet(petId: String) {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null

            val result = petRepository.deletePet(petId)
            result.onSuccess {
                petLocalCache.deletePet(petId)
            }.onFailure {
                _errorMessage.value = "Failed to delete pet."
            }

            _isLoading.value = false
        }
    }

    fun selectPet(petId: String) {
        petLocalCache.selectPet(petId)
    }

    fun addLog(petId: String, date: LocalDate, type: LogType, note: String) {
        viewModelScope.launch {
            logRepository.addLog(petId, date, type, note)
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

    fun clearErrorMessage() {
        _errorMessage.value = null
    }
}