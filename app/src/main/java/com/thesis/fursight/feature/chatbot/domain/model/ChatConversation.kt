package com.thesis.fursight.feature.chatbot.domain.model

data class ChatConversation(
    val id: String,
    val title: String,
    val lastMessageAt: String
)

data class ChatReply(
    val text: String,
    val conversationId: String?,
    val historySaved: Boolean,
    /** The saved assistant message id; null when the reply was not stored. */
    val messageId: String? = null
)
