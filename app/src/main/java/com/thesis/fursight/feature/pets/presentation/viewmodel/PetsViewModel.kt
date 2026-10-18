package com.thesis.fursight.feature.pets.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thesis.fursight.core.model.Pet
import com.thesis.fursight.feature.pets.domain.model.BreedCatalog
import com.thesis.fursight.feature.pets.domain.repository.BreedCatalogRepository
import com.thesis.fursight.feature.pets.domain.repository.PetRepository
import com.thesis.fursight.feature.pets.presentation.state.PetsUiState
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class PetsViewModel(
    private val petRepository: PetRepository,
    private val breedCatalogRepository: BreedCatalogRepository
) : ViewModel() {

    private val isLoading = MutableStateFlow(true)
    private val hasLoaded = MutableStateFlow(false)
    private val errorMessage = MutableStateFlow<String?>(null)
    private val _breedCatalog = MutableStateFlow<BreedCatalog?>(null)
    private var breedCatalogJob: Job? = null
    private var loadJob: Job? = null

    val state: StateFlow<PetsUiState> = combine(
        combine(
            petRepository.pets,
            petRepository.selectedPetId,
            petRepository.lastActivePetId,
        ) { pets, selectedPetId, lastActivePetId ->
            Triple(pets, selectedPetId, lastActivePetId)
        },
        isLoading,
        hasLoaded,
        errorMessage
    ) { repo, loading, loaded, error ->
        PetsUiState(
            pets = repo.first,
            selectedPetId = repo.second,
            lastActivePetId = repo.third,
            isLoading = loading,
            hasLoaded = loaded,
            errorMessage = error
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = PetsUiState()
    )

    val breedCatalog: StateFlow<BreedCatalog?> = _breedCatalog.asStateFlow()

    fun clearErrorMessage() {
        errorMessage.value = null
    }

    fun ensureBreedCatalog() {
        if (breedCatalogJob?.isActive == true || _breedCatalog.value != null) return
        breedCatalogJob = viewModelScope.launch {
            breedCatalogRepository.getBreedCatalog()
                .onSuccess { catalog -> _breedCatalog.value = catalog }
        }
    }

    fun loadPets() {
        if (loadJob?.isActive == true) return
        isLoading.value = true
        errorMessage.value = null
        loadJob = viewModelScope.launch {
            try {
                petRepository.getPetsForCurrentUser()
                    .onFailure {
                        errorMessage.value =
                            "Failed to load pets. Please check your internet connection."
                    }
            } finally {
                isLoading.value = false
                hasLoaded.value = true
            }
        }
    }

    fun addPet(pet: Pet) {
        viewModelScope.launch {
            isLoading.value = true
            errorMessage.value = null

            petRepository.createPet(pet)
                .onFailure {
                    errorMessage.value =
                        "Failed to add pet. Please check your internet connection."
                }

            isLoading.value = false
        }
    }

    fun updatePet(pet: Pet) {
        viewModelScope.launch {
            isLoading.value = true
            errorMessage.value = null

            petRepository.updatePet(pet)
                .onFailure {
                    errorMessage.value =
                        "Failed to update pet. Please check your internet connection."
                }

            isLoading.value = false
        }
    }

    fun deletePet(petId: String) {
        viewModelScope.launch {
            isLoading.value = true
            errorMessage.value = null

            val imageUrl = state.value.pets.firstOrNull { it.id == petId }?.imageUri
            petRepository.deletePetWithImage(petId, imageUrl)
                .onFailure {
                    errorMessage.value =
                        "Failed to delete pet. Please check your internet connection."
                }

            isLoading.value = false
        }
    }

    fun selectPet(petId: String) {
        petRepository.selectPet(petId)
    }

    fun clearPets() {
        loadJob?.cancel()
        loadJob = null
        petRepository.clearPets()
        isLoading.value = true
        hasLoaded.value = false
        errorMessage.value = null
    }

    fun upsertPet(
        pet: Pet,
        newImageUri: String?,
        oldImageUrl: String?,
        onResult: (Boolean) -> Unit = {}
    ) {
        val existingPet = state.value.pets.find { it.id == pet.id }
        viewModelScope.launch {
            isLoading.value = true
            errorMessage.value = null
            val result = when {
                existingPet == null && newImageUri != null ->
                    petRepository.createPetWithImage(pet, newImageUri).map { Unit }
                existingPet == null -> petRepository.createPet(pet).map { Unit }
                newImageUri != null -> petRepository.updatePetWithImage(pet, newImageUri, oldImageUrl)
                else -> petRepository.updatePet(pet)
            }
            result.onFailure {
                errorMessage.value = "Could not save your pet. Check the photo size and connection."
            }
            isLoading.value = false
            onResult(result.isSuccess)
        }
    }
}
