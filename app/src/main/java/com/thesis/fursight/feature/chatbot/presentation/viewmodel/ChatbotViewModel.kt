package com.thesis.fursight.feature.chatbot.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thesis.fursight.core.domain.PetCareContextProvider
import com.thesis.fursight.core.model.Pet
import com.thesis.fursight.feature.chatbot.domain.model.ChatConversation
import com.thesis.fursight.feature.chatbot.domain.model.ChatFeedback
import com.thesis.fursight.feature.chatbot.domain.model.FeedbackReason
import com.thesis.fursight.feature.chatbot.domain.model.ChatMessage
import com.thesis.fursight.feature.chatbot.domain.model.ChatRole
import com.thesis.fursight.feature.chatbot.domain.model.ChatServiceException
import com.thesis.fursight.feature.chatbot.domain.repository.PhiRepository
import com.thesis.fursight.feature.chatbot.presentation.state.NearbyVetLookupResult
import com.thesis.fursight.feature.chatbot.presentation.state.NearbyVetSearch
import com.thesis.fursight.feature.chatbot.presentation.state.isNearbyVetLookupIntent
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.IOException
import java.io.InterruptedIOException
import java.time.Instant
import java.util.UUID

private const val GENERIC_SEND_ERROR = "FurSight AI couldn't complete that request. Please try again."

data class ChatSendFailure(
    val draft: String,
    val selectedPetIds: Set<String>,
    val message: String,
    val canRetry: Boolean
)

class ChatbotViewModel(
    private val contextProvider: PetCareContextProvider,
    private val phiRepository: PhiRepository
) : ViewModel() {
    val pets: StateFlow<List<Pet>> = contextProvider.pets
    val selectedPetId: StateFlow<String?> = contextProvider.selectedPetId
    val lastActivePetId: StateFlow<String?> = contextProvider.lastActivePetId

    private val _messages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val messages: StateFlow<List<ChatMessage>> = _messages.asStateFlow()

    private val _conversations = MutableStateFlow<List<ChatConversation>>(emptyList())
    val conversations: StateFlow<List<ChatConversation>> = _conversations.asStateFlow()

    private val _activeConversationId = MutableStateFlow<String?>(null)
    val activeConversationId: StateFlow<String?> = _activeConversationId.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _isHistoryLoading = MutableStateFlow(false)
    val isHistoryLoading: StateFlow<Boolean> = _isHistoryLoading.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _sendFailure = MutableStateFlow<ChatSendFailure?>(null)
    val sendFailure: StateFlow<ChatSendFailure?> = _sendFailure.asStateFlow()

    private val _nearbyVetSearch = MutableStateFlow<NearbyVetSearch?>(null)
    internal val nearbyVetSearch: StateFlow<NearbyVetSearch?> = _nearbyVetSearch.asStateFlow()

    private data class SendAttempt(
        val selectedPetIds: Set<String>,
        val text: String,
        val conversationId: String?,
        val requestId: String
    )

    // A lost response may already be saved server-side. Retry the same exchange ID
    // only for an unchanged question in the same chat and pet scope.
    private var failedAttempt: SendAttempt? = null

    // Tracked so sign-out can cancel in-flight work and a late reply can never
    // repopulate chat state that belongs to a different account.
    private var sendJob: Job? = null
    private var historyJob: Job? = null
    private var openJob: Job? = null
    private var renameJob: Job? = null
    private var deleteJob: Job? = null
    private var feedbackJob: Job? = null

    fun clearError() {
        _errorMessage.value = null
    }

    fun clearSendFailure() {
        _sendFailure.value = null
    }

    fun sendMessage(selectedPetIds: Set<String>, userMessage: String): Boolean {
        if (_isLoading.value || openJob?.isActive == true) return false
        val text = userMessage.trim().ifBlank { return false }
        _nearbyVetSearch.value = null
        val conversationId = _activeConversationId.value
        val attempt = failedAttempt?.takeIf {
            it.text == text && it.selectedPetIds == selectedPetIds && it.conversationId == conversationId
        } ?: SendAttempt(selectedPetIds.toSet(), text, conversationId, UUID.randomUUID().toString())
        failedAttempt = null
        _sendFailure.value = null
        _isLoading.value = true
        _errorMessage.value = null
        val sentAt = Instant.now().toString()
        val pendingMessage = ChatMessage(
            role = ChatRole.USER,
            text = text,
            createdAt = sentAt,
            contextPetIds = attempt.selectedPetIds.toList()
        )
        _messages.value += pendingMessage
        sendJob = viewModelScope.launch {
            try {
                val result = phiRepository.sendMessage(
                    selectedPetIds = pendingMessage.contextPetIds,
                    userMessage = attempt.text,
                    conversationId = attempt.conversationId,
                    requestId = attempt.requestId
                )
                ensureActive()
                result.onSuccess { reply ->
                    val receivedAt = Instant.now().toString()
                    _messages.value += ChatMessage(
                        role = ChatRole.AI,
                        text = reply.text,
                        id = reply.messageId,
                        createdAt = receivedAt,
                        contextPetIds = reply.focusPetIds,
                        sourceCitation = reply.sourceCitation
                    )
                    _activeConversationId.value = reply.conversationId
                    if (reply.historySaved) refreshHistory()
                }.onFailure { error ->
                    _messages.value = _messages.value.dropLast(1)
                    failedAttempt = attempt
                    _sendFailure.value = ChatSendFailure(
                        draft = attempt.text,
                        selectedPetIds = attempt.selectedPetIds,
                        message = sendErrorMessage(error),
                        canRetry = when (error) {
                            is ChatServiceException -> error.canRetry
                            is IllegalArgumentException -> false
                            else -> true
                        }
                    )
                }
            } finally {
                if (isActive) _isLoading.value = false
            }
        }
        return true
    }

    internal fun findNearbyVets(message: String, lookup: suspend () -> NearbyVetLookupResult): Boolean {
        if (_isLoading.value || openJob?.isActive == true || !isNearbyVetLookupIntent(message)) return false
        val request = message.trim()
        _nearbyVetSearch.value = NearbyVetSearch(request)
        failedAttempt = null
        _sendFailure.value = null
        _errorMessage.value = null
        _isLoading.value = true
        sendJob = viewModelScope.launch {
            try {
                val result = try {
                    lookup()
                } catch (error: CancellationException) {
                    throw error
                } catch (_: Exception) {
                    NearbyVetLookupResult.LookupFailed
                }
                ensureActive()
                _nearbyVetSearch.value = NearbyVetSearch(request, result)
            } finally {
                if (isActive) _isLoading.value = false
            }
        }
        return true
    }

    fun refreshHistory() {
        if (_isHistoryLoading.value) return
        _isHistoryLoading.value = true
        historyJob = viewModelScope.launch {
            try {
                phiRepository.getConversations()
                    .onSuccess { _conversations.value = it }
                    .onFailure {
                        _errorMessage.value = "Could not load saved conversations."
                    }
            } finally {
                _isHistoryLoading.value = false
            }
        }
    }

    fun openConversation(conversationId: String, onLoaded: (List<String>) -> Unit) {
        if (_isLoading.value) return
        _isHistoryLoading.value = true
        openJob = viewModelScope.launch {
            try {
                phiRepository.getMessages(conversationId)
                    .onSuccess { loaded ->
                        _messages.value = loaded
                        _nearbyVetSearch.value = null
                        _activeConversationId.value = conversationId
                        _errorMessage.value = null
                        failedAttempt = null
                        _sendFailure.value = null
                        onLoaded(loaded.lastOrNull { it.role == ChatRole.USER }?.contextPetIds.orEmpty())
                    }
                    .onFailure { _errorMessage.value = "Could not open that conversation." }
            } finally {
                _isHistoryLoading.value = false
            }
        }
    }

    fun renameConversation(conversationId: String, title: String) {
        val trimmed = title.trim()
        if (trimmed.isEmpty() || trimmed.length > 120) return
        renameJob = viewModelScope.launch {
            phiRepository.renameConversation(conversationId, trimmed)
                .onSuccess { refreshHistory() }
                .onFailure { _errorMessage.value = "Could not rename that conversation." }
        }
    }

    fun deleteConversation(conversationId: String) {
        deleteJob = viewModelScope.launch {
            phiRepository.deleteConversation(conversationId)
                .onSuccess {
                    _conversations.value = _conversations.value.filterNot { it.id == conversationId }
                    if (_activeConversationId.value == conversationId) newChat()
                }
                .onFailure { _errorMessage.value = "Could not delete that conversation." }
        }
    }

    fun newChat() {
        if (_isLoading.value) return
        _messages.value = emptyList()
        _nearbyVetSearch.value = null
        _activeConversationId.value = null
        _errorMessage.value = null
        failedAttempt = null
        _sendFailure.value = null
    }

    /**
     * Thumbs up / down on a saved AI reply. The UI updates at once and the rating is
     * saved; if saving fails the previous rating comes back with an error message.
     * Tapping the selected thumb again removes the rating.
     */
    fun toggleFeedback(target: ChatMessage, feedback: ChatFeedback) {
        if (target.role != ChatRole.AI) return
        val messageId = target.id ?: return
        // One save at a time, so quick double taps cannot reach the server out of order.
        if (feedbackJob?.isActive == true) return
        val current = _messages.value.firstOrNull { it.role == ChatRole.AI && it.id == messageId } ?: return
        val previous = current.feedback
        val previousReason = current.feedbackReason
        val next = if (previous == feedback) null else feedback
        // Any change of rating clears the reason: a reason only explains a thumbs-down.
        setLocalFeedback(messageId, next, null)
        feedbackJob = viewModelScope.launch {
            phiRepository.setFeedback(messageId, previous, next)
                .onFailure {
                    setLocalFeedback(messageId, previous, previousReason)
                    _errorMessage.value = "Could not save your feedback. Please try again."
                }
        }
    }

    /**
     * Why a thumbs-down reply was not helpful. Tapping the chosen reason again clears it.
     * Like the rating, it shows at once and comes back if saving fails.
     */
    fun chooseFeedbackReason(target: ChatMessage, reason: FeedbackReason) {
        val messageId = target.id ?: return
        if (feedbackJob?.isActive == true) return
        val current = _messages.value.firstOrNull { it.role == ChatRole.AI && it.id == messageId } ?: return
        if (current.feedback != ChatFeedback.NEGATIVE) return
        val previousReason = current.feedbackReason
        val next = if (previousReason == reason) null else reason
        setLocalFeedback(messageId, ChatFeedback.NEGATIVE, next)
        feedbackJob = viewModelScope.launch {
            phiRepository.setFeedbackReason(messageId, next)
                .onFailure {
                    setLocalFeedback(messageId, ChatFeedback.NEGATIVE, previousReason)
                    _errorMessage.value = "Could not save your feedback. Please try again."
                }
        }
    }

    private fun setLocalFeedback(messageId: String, feedback: ChatFeedback?, reason: FeedbackReason?) {
        _messages.value = _messages.value.map { message ->
            if (message.role == ChatRole.AI && message.id == messageId) {
                message.copy(feedback = feedback, feedbackReason = reason.takeIf { feedback == ChatFeedback.NEGATIVE })
            } else {
                message
            }
        }
    }

    private fun sendErrorMessage(error: Throwable): String = when (error) {
        is IllegalArgumentException -> "Please keep your question under 4,000 characters."
        is ChatServiceException -> error.message ?: GENERIC_SEND_ERROR
        is InterruptedIOException -> "FurSight AI took too long to reply."
        is IOException -> "Can't reach FurSight AI. Check your connection and try again."
        else -> GENERIC_SEND_ERROR
    }


    /**
     * Drops every trace of the current conversation. Called from the sign-out
     * funnel so a conversation started by one account is never shown to the
     * next account signed in on the same device.
     */
    fun clearChat() {
        sendJob?.cancel()
        historyJob?.cancel()
        openJob?.cancel()
        renameJob?.cancel()
        deleteJob?.cancel()
        feedbackJob?.cancel()
        feedbackJob = null
        sendJob = null
        historyJob = null
        openJob = null
        renameJob = null
        deleteJob = null
        _messages.value = emptyList()
        _nearbyVetSearch.value = null
        _conversations.value = emptyList()
        _activeConversationId.value = null
        _errorMessage.value = null
        failedAttempt = null
        _sendFailure.value = null
        _isLoading.value = false
        _isHistoryLoading.value = false
    }
}
