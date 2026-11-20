package com.thesis.fursight.feature.chatbot.data.repository

import com.thesis.fursight.feature.chatbot.data.remote.PhiRemoteDataSource
import com.thesis.fursight.feature.chatbot.domain.model.ChatConversation
import com.thesis.fursight.feature.chatbot.domain.model.ChatFeedback
import com.thesis.fursight.feature.chatbot.domain.model.FeedbackReason
import com.thesis.fursight.feature.chatbot.domain.model.ChatMessage
import com.thesis.fursight.feature.chatbot.domain.model.ChatReply
import com.thesis.fursight.feature.chatbot.domain.repository.PhiRepository
import kotlinx.coroutines.CancellationException

class DefaultPhiRepository(
    private val remoteDataSource: PhiRemoteDataSource
) : PhiRepository {
    override suspend fun sendMessage(
        selectedPetIds: List<String>,
        userMessage: String,
        conversationId: String?,
        requestId: String
    ): Result<ChatReply> = runCatching {
        require(userMessage.isNotBlank() && userMessage.length <= 4_000) {
            "Please keep your question under 4,000 characters."
        }
        remoteDataSource.sendMessage(
            selectedPetIds = selectedPetIds.distinct(),
            userMessage = userMessage,
            conversationId = conversationId,
            saveHistory = true,
            requestId = requestId
        ).getOrThrow()
    }.onFailure { if (it is CancellationException) throw it }

    override suspend fun getConversations(): Result<List<ChatConversation>> =
        remoteDataSource.getConversations()

    override suspend fun getMessages(conversationId: String): Result<List<ChatMessage>> =
        remoteDataSource.getMessages(conversationId)

    override suspend fun renameConversation(conversationId: String, title: String): Result<Unit> =
        remoteDataSource.renameConversation(conversationId, title)

    override suspend fun deleteConversation(conversationId: String): Result<Unit> =
        remoteDataSource.deleteConversation(conversationId)

    override suspend fun setFeedback(
        messageId: String,
        previous: ChatFeedback?,
        next: ChatFeedback?
    ): Result<Unit> = when {
        previous == next -> Result.success(Unit)
        next == null -> remoteDataSource.deleteFeedback(messageId)
        previous == null -> remoteDataSource.insertFeedback(messageId, next)
        else -> remoteDataSource.updateFeedback(messageId, next)
    }

    override suspend fun setFeedbackReason(messageId: String, reason: FeedbackReason?): Result<Unit> =
        remoteDataSource.updateFeedbackReason(messageId, reason)

}
