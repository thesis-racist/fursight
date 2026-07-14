package com.thesis.fursight.feature.chatbot.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thesis.fursight.core.domain.PetCareContextProvider
import com.thesis.fursight.core.model.Pet
import com.thesis.fursight.feature.chatbot.domain.model.ChatMessage
import com.thesis.fursight.feature.chatbot.domain.model.ChatRole
import com.thesis.fursight.feature.chatbot.domain.repository.PhiRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class ChatbotViewModel(
    private val contextProvider: PetCareContextProvider,
    private val phiRepository: PhiRepository
) : ViewModel() {

    val pets: StateFlow<List<Pet>> = contextProvider.pets
    val selectedPetId: StateFlow<String?> = contextProvider.selectedPetId
    val lastActivePetId: StateFlow<String?> = contextProvider.lastActivePetId

    private val logs = contextProvider.logs

    private val _messages = MutableStateFlow(initialMessages())
    val messages: StateFlow<List<ChatMessage>> = _messages.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    fun sendMessage(
        selectedPetIds: Set<String>,
        userMessage: String
    ) {
        val trimmedMessage = userMessage.trim()
        if (trimmedMessage.isEmpty()) {
            return
        }

        _messages.value += ChatMessage(
            role = ChatRole.USER,
            text = trimmedMessage
        )

        viewModelScope.launch {
            _isLoading.value = true

            try {
                val selectedPets = pets.value.filter {
                    it.id in selectedPetIds
                }

                val relatedLogs = if (selectedPets.isEmpty()) {
                    logs.value
                        .sortedByDescending { it.createdAtMillis }
                        .take(12)
                } else {
                    val selectedIds = selectedPets
                        .map { it.id }
                        .toSet()

                    logs.value
                        .filter { it.petId in selectedIds }
                        .sortedByDescending { it.createdAtMillis }
                        .take(12)
                }

                val reply = phiRepository.generatePetCareReply(
                    selectedPets = selectedPets,
                    relatedLogs = relatedLogs,
                    userMessage = trimmedMessage
                )

                _messages.value += ChatMessage(
                    role = ChatRole.AI,
                    text = reply
                )
            } catch (_: Exception) {
                _messages.value += ChatMessage(
                    role = ChatRole.AI,
                    text = "Sorry, I couldn't generate a response right now. Please try again."
                )
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun clearChat() {
        _messages.value = initialMessages()
    }

    private companion object {
        fun initialMessages(): List<ChatMessage> = listOf(
            ChatMessage(
                role = ChatRole.AI,
                text = "Hi! I can provide general and safety-focused pet-care guidance. Choose one or more pets above, or ask in general mode."
            )
        )
    }
}
