package com.thesis.fursight.feature.pets.presentation.state

import com.thesis.fursight.core.model.Pet


data class PetsUiState(
    val pets: List<Pet> = emptyList(),
    val selectedPetId: String? = null,
    val lastActivePetId: String? = null,
    val isLoading: Boolean = true,
    val hasLoaded: Boolean = false,
    val errorMessage: String? = null,
)
