package com.thesis.fursight.feature.chatbot.domain.repository

import com.thesis.fursight.feature.logs.domain.model.LogEntry
import com.thesis.fursight.feature.pets.domain.model.Pet

/**
 * Repository interface for AI-powered pet care advice.
 * Pure Kotlin — implementations reside in the data layer.
 */
interface PhiRepository {
    suspend fun generatePetCareReply(
        selectedPets: List<Pet>,
        relatedLogs: List<LogEntry>,
        userMessage: String
    ): String
}