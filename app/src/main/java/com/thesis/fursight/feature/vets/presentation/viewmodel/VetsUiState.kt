package com.thesis.fursight.feature.vets.presentation.viewmodel

import com.thesis.fursight.feature.vets.presentation.state.VetClinicUi

internal sealed class VetsUiState {
    data object Loading : VetsUiState()
    data class Success(val clinics: List<VetClinicUi>) : VetsUiState()
    data class Error(val message: String) : VetsUiState()
}