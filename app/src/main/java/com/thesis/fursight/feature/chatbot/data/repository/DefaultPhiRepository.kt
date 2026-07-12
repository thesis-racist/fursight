package com.thesis.fursight.feature.chatbot.data.repository

import com.thesis.fursight.feature.chatbot.data.repository.PhiRepository as LegacyPhiRepository
import com.thesis.fursight.feature.chatbot.domain.repository.PhiRepository
import com.thesis.fursight.feature.logs.domain.model.LogEntry
import com.thesis.fursight.feature.pets.domain.model.Pet

/**
 * Implementation of domain [PhiRepository] delegating to the legacy implementation.
 */
class DefaultPhiRepository(
    private val legacy: LegacyPhiRepository
) : PhiRepository {

    override suspend fun generatePetCareReply(
        selectedPets: List<Pet>,
        relatedLogs: List<LogEntry>,
        userMessage: String
    ): String {
        return legacy.generatePetCareReply(selectedPets, relatedLogs, userMessage)
    }
}