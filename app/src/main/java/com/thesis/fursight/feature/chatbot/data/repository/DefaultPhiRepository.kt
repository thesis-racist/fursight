package com.thesis.fursight.feature.chatbot.data.repository

import com.thesis.fursight.feature.chatbot.data.remote.PhiRemoteDataSource
import com.thesis.fursight.feature.chatbot.domain.repository.PhiRepository


class DefaultPhiRepository(
    private val remoteDataSource: PhiRemoteDataSource
) : PhiRepository {

    override suspend fun generatePetCareReply(
        selectedPetIds: List<String>,
        userMessage: String
    ): String {
        return remoteDataSource.generatePetCareReply(selectedPetIds, userMessage)
    }
}