package com.thesis.fursight.feature.chatbot.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thesis.fursight.core.domain.AI_SUGGESTIONS_DEFAULT_ENABLED
import com.thesis.fursight.core.domain.AiSuggestionsProvider
import com.thesis.fursight.core.domain.PetCareContextProvider
import com.thesis.fursight.core.model.Pet
import com.thesis.fursight.feature.chatbot.domain.model.ChatConversation
import com.thesis.fursight.feature.chatbot.domain.model.ChatMessage
import com.thesis.fursight.feature.chatbot.domain.model.ChatRole
import com.thesis.fursight.feature.chatbot.domain.repository.PhiRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant

class ChatbotViewModel(
    private val contextProvider: PetCareContextProvider,
    private val phiRepository: PhiRepository,
    private val aiSuggestionsProvider: AiSuggestionsProvider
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

    fun clearError() {
        _errorMessage.value = null
    }

    val suggestionsEnabled: StateFlow<Boolean> =
        aiSuggestionsProvider.enabled.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = AI_SUGGESTIONS_DEFAULT_ENABLED
        )

    fun setSuggestionsEnabled(enabled: Boolean) {
        viewModelScope.launch { aiSuggestionsProvider.setEnabled(enabled) }
    }

    fun sendMessage(selectedPetIds: Set<String>, userMessage: String) {
        if (_isLoading.value) return
        val text = userMessage.trim().ifBlank { return }
        _isLoading.value = true
        _errorMessage.value = null
        val sentAt = Instant.now().toString()
        val pendingMessage = ChatMessage(
            role = ChatRole.USER,
            text = text,
            createdAt = sentAt,
            contextPetIds = selectedPetIds.toList()
        )
        _messages.value += pendingMessage
        viewModelScope.launch {
            try {
                val result = phiRepository.sendMessage(
                    selectedPetIds = selectedPetIds.toList(),
                    userMessage = text,
                    conversationId = _activeConversationId.value
                )
                result.onSuccess { reply ->
                    val receivedAt = Instant.now().toString()
                    _messages.value += ChatMessage(role = ChatRole.AI, text = reply.text, createdAt = receivedAt)
                    _activeConversationId.value = reply.conversationId
                    if (reply.historySaved) refreshHistory()
                }.onFailure { error ->
                    _messages.value = _messages.value.dropLast(1)
                    _errorMessage.value = if (error is IllegalArgumentException) {
                        "Please keep your question under 4,000 characters."
                    } else {
                        "FurSight AI couldn't complete that request. Please try again."
                    }
                }
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun refreshHistory() {
        if (_isHistoryLoading.value) return
        _isHistoryLoading.value = true
        viewModelScope.launch {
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
        viewModelScope.launch {
            try {
                phiRepository.getMessages(conversationId)
                    .onSuccess { loaded ->
                        _messages.value = loaded
                        _activeConversationId.value = conversationId
                        _errorMessage.value = null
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
        viewModelScope.launch {
            phiRepository.renameConversation(conversationId, trimmed)
                .onSuccess { refreshHistory() }
                .onFailure { _errorMessage.value = "Could not rename that conversation." }
        }
    }

    fun deleteConversation(conversationId: String) {
        viewModelScope.launch {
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
        _activeConversationId.value = null
        _errorMessage.value = null
    }
}
