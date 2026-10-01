package com.thesis.fursight.feature.chatbot.domain.repository

import com.thesis.fursight.feature.chatbot.domain.model.ChatConversation
import com.thesis.fursight.feature.chatbot.domain.model.ChatMessage
import com.thesis.fursight.feature.chatbot.domain.model.ChatReply

interface PhiRepository {
    suspend fun sendMessage(
        selectedPetIds: List<String>,
        userMessage: String,
        conversationId: String?
    ): Result<ChatReply>

    suspend fun getConversations(): Result<List<ChatConversation>>

    suspend fun getMessages(conversationId: String): Result<List<ChatMessage>>

    suspend fun renameConversation(conversationId: String, title: String): Result<Unit>

    suspend fun deleteConversation(conversationId: String): Result<Unit>

}
