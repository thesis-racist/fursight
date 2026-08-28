package com.thesis.fursight.feature.chatbot.domain.repository


interface PhiRepository {
    suspend fun generatePetCareReply(
        selectedPetIds: List<String>,
        userMessage: String
    ): String
}