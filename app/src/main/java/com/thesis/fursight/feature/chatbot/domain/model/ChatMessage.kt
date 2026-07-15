package com.thesis.fursight.feature.chatbot.domain.model


data class ChatMessage(
    val role: ChatRole,
    val text: String
)

enum class ChatRole {
    USER,
    AI
}