package com.thesis.fursight.feature.dashboard.presentation.state

import com.thesis.fursight.core.ui.UiState
import com.thesis.fursight.feature.logs.domain.model.LogEntry
import com.thesis.fursight.feature.pets.domain.model.Pet

/**
 * UI state for the home/dashboard screen.
 */
data class HomeUiState(
    val pets: List<Pet> = emptyList(),
    val logs: List<LogEntry> = emptyList(),
    val selectedPetId: String? = null,
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)