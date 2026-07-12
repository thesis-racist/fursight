package com.thesis.fursight.feature.chatbot.domain.model

/**
 * Domain model representing a chat message in the AI pet-care assistant.
 */
data class ChatMessage(
    val role: ChatRole,
    val text: String
)

enum class ChatRole {
    USER,
    AI
}