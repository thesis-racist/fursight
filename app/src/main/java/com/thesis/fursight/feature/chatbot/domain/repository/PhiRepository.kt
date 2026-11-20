package com.thesis.fursight.feature.chatbot.domain.repository

import com.thesis.fursight.feature.chatbot.domain.model.ChatConversation
import com.thesis.fursight.feature.chatbot.domain.model.ChatFeedback
import com.thesis.fursight.feature.chatbot.domain.model.FeedbackReason
import com.thesis.fursight.feature.chatbot.domain.model.ChatMessage
import com.thesis.fursight.feature.chatbot.domain.model.ChatReply

interface PhiRepository {
    suspend fun sendMessage(
        selectedPetIds: List<String>,
        userMessage: String,
        conversationId: String?,
        requestId: String
    ): Result<ChatReply>

    suspend fun getConversations(): Result<List<ChatConversation>>

    suspend fun getMessages(conversationId: String): Result<List<ChatMessage>>

    suspend fun renameConversation(conversationId: String, title: String): Result<Unit>

    suspend fun deleteConversation(conversationId: String): Result<Unit>

    /**
     * Moves a saved assistant message's rating from [previous] to [next]; a null [next]
     * removes it. Feedback stores only the rating, never message or pet content.
     */
    suspend fun setFeedback(messageId: String, previous: ChatFeedback?, next: ChatFeedback?): Result<Unit>

    /** Saves why a thumbs-down reply was not helpful; null clears the reason. */
    suspend fun setFeedbackReason(messageId: String, reason: FeedbackReason?): Result<Unit>

}
