package com.thesis.fursight.feature.chatbot.domain.model


data class ChatMessage(
    val role: ChatRole,
    val text: String,
    val id: String? = null,
    val createdAt: String? = null,
    val contextPetIds: List<String> = emptyList()
)

enum class ChatRole {
    USER,
    AI
}
