package com.thesis.fursight.feature.chatbot.data.repository

import com.thesis.fursight.core.model.LogEntry
import com.thesis.fursight.core.model.Pet
import com.thesis.fursight.feature.chatbot.data.remote.PhiRemoteDataSource
import com.thesis.fursight.feature.chatbot.domain.repository.PhiRepository

/**
 * Implementation of domain [PhiRepository] delegating to the legacy implementation.
 */
class DefaultPhiRepository(
    private val remoteDataSource: PhiRemoteDataSource
) : PhiRepository {

    override suspend fun generatePetCareReply(
        selectedPets: List<Pet>,
        relatedLogs: List<LogEntry>,
        userMessage: String
    ): String {
        return remoteDataSource.generatePetCareReply(selectedPets, relatedLogs, userMessage)
    }
}