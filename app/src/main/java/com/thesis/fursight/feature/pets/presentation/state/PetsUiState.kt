package com.thesis.fursight.feature.pets.presentation.state

import com.thesis.fursight.core.model.Pet


data class PetsUiState(
    val pets: List<Pet> = emptyList(),
    val selectedPetId: String? = null,
    val lastActivePetId: String? = null,
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
)
