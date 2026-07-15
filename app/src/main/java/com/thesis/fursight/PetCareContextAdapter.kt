package com.thesis.fursight

import com.thesis.fursight.core.domain.PetCareContextProvider
import com.thesis.fursight.core.model.LogEntry
import com.thesis.fursight.core.model.Pet
import com.thesis.fursight.feature.logs.domain.repository.LogRepository
import com.thesis.fursight.feature.pets.domain.repository.PetRepository
import kotlinx.coroutines.flow.StateFlow

class PetCareContextAdapter(
    petRepository: PetRepository,
    logRepository: LogRepository
) : PetCareContextProvider {
    override val pets: StateFlow<List<Pet>> = petRepository.pets
    override val selectedPetId: StateFlow<String?> = petRepository.selectedPetId
    override val lastActivePetId: StateFlow<String?> = petRepository.lastActivePetId
    override val logs: StateFlow<List<LogEntry>> = logRepository.observeLogs()
}
