package com.thesis.fursight.feature.pets.presentation.state

import com.thesis.fursight.core.model.Pet

/**
 * Observable state for pet management and pet selection.
 */
data class PetsUiState(
    val pets: List<Pet> = emptyList(),
    val selectedPetId: String? = null,
    val lastActivePetId: String? = null,
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)
