package com.thesis.fursight.feature.chatbot.domain.model


data class ChatMessage(
    val role: ChatRole,
    val text: String,
    val id: String? = null,
    val createdAt: String? = null,
    val contextPetIds: List<String> = emptyList(),
    val feedback: ChatFeedback? = null,
    /** Why a thumbs-down was given; always null for a thumbs-up or no rating. */
    val feedbackReason: FeedbackReason? = null,
)

enum class ChatRole {
    USER,
    AI
}
