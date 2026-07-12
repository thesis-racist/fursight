package com.thesis.fursight.feature.pets.data.local

import com.thesis.fursight.feature.pets.domain.model.Pet
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * In-memory local cache for pet data.
 * Acts as the single source of truth for UI state — provides immediate feedback
 * without waiting for network round-trips.
 *
 * This refactors the legacy Repository.kt into a dedicated data source.
 */
class PetLocalCache {

    private val _pets = MutableStateFlow<List<Pet>>(emptyList())
    val pets: StateFlow<List<Pet>> = _pets.asStateFlow()

    private val _selectedPetId = MutableStateFlow<String?>(null)
    val selectedPetId: StateFlow<String?> = _selectedPetId.asStateFlow()

    private val _lastActivePetId = MutableStateFlow<String?>(null)
    val lastActivePetId: StateFlow<String?> = _lastActivePetId.asStateFlow()

    fun addPet(pet: Pet) {
        _pets.update { it + pet }
        _selectedPetId.value = pet.id
        _lastActivePetId.value = pet.id
    }

    fun updatePet(pet: Pet) {
        _pets.update { pets ->
            pets.map { if (it.id == pet.id) pet else it }
        }
        _selectedPetId.value = pet.id
        _lastActivePetId.value = pet.id
    }

    fun deletePet(petId: String) {
        _pets.update { pets ->
            val remaining = pets.filterNot { it.id == petId }
            if (_selectedPetId.value == petId) {
                _selectedPetId.value = remaining.firstOrNull()?.id
            }
            if (_lastActivePetId.value == petId) {
                _lastActivePetId.value = remaining.firstOrNull()?.id
            }
            remaining
        }
    }

    fun selectPet(petId: String) {
        _selectedPetId.value = petId
        _lastActivePetId.value = petId
    }

    fun setPets(pets: List<Pet>) {
        _pets.value = pets
        val newSelectedId = _selectedPetId.value?.let { selectedId ->
            if (pets.any { it.id == selectedId }) selectedId else pets.firstOrNull()?.id
        } ?: pets.firstOrNull()?.id
        _selectedPetId.value = newSelectedId
        _lastActivePetId.value = newSelectedId
    }

    fun getSelectedPet(): Pet? {
        val id = _selectedPetId.value ?: return null
        return _pets.value.find { it.id == id }
    }
}