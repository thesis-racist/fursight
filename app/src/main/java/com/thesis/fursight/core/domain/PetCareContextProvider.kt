package com.thesis.fursight.core.domain

import com.thesis.fursight.core.model.LogEntry
import com.thesis.fursight.core.model.Pet
import kotlinx.coroutines.flow.StateFlow

interface PetCareContextProvider {
    val pets: StateFlow<List<Pet>>
    val selectedPetId: StateFlow<String?>
    val lastActivePetId: StateFlow<String?>
    val logs: StateFlow<List<LogEntry>>
}
