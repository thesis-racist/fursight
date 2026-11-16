package com.thesis.fursight.feature.chatbot.domain.model

data class ChatConversation(
    val id: String,
    val title: String,
    val lastMessageAt: String,
    /** Every pet that was in context at any point of the conversation. */
    val petIds: List<String> = emptyList(),
    /** The latest reply, for a one-glance preview; null when it could not be loaded. */
    val preview: String? = null,
    /** Messages in the conversation (questions and replies); 0 when unknown. */
    val messageCount: Int = 0
)

data class ChatReply(
    val text: String,
    val conversationId: String?,
    val historySaved: Boolean,
    /** The saved assistant message id; null when the reply was not stored. */
    val messageId: String? = null,
    /** The pets the answer was about (picked or named); empty for general guidance. */
    val focusPetIds: List<String> = emptyList(),
    /** The knowledge-base passage the answer was based on (book, section, page); null when none. */
    val sourceCitation: String? = null
)
