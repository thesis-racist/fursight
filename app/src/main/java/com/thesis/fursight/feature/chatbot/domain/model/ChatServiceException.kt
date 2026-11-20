package com.thesis.fursight.feature.chatbot.domain.model

/** A failed AI or chat-history call whose [message] is safe to show to the owner. */
class ChatServiceException(
    message: String,
    val canRetry: Boolean = false
) : IllegalStateException(message)
