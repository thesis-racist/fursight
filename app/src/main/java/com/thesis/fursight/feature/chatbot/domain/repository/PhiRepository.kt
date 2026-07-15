package com.thesis.fursight.feature.chatbot.domain.repository

import com.thesis.fursight.core.model.LogEntry
import com.thesis.fursight.core.model.Pet


interface PhiRepository {
    suspend fun generatePetCareReply(
        selectedPets: List<Pet>,
        relatedLogs: List<LogEntry>,
        userMessage: String
    ): String
}