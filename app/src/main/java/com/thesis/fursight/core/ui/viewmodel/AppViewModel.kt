package com.thesis.fursight.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.thesis.fursight.feature.chatbot.data.repository.PhiRepository
import com.thesis.fursight.feature.logs.data.repository.AppState
import com.thesis.fursight.feature.logs.domain.model.LogEntry
import com.thesis.fursight.feature.logs.domain.model.LogType
import com.thesis.fursight.feature.pets.domain.model.Pet
import com.thesis.fursight.feature.pets.data.PetRepository
import com.thesis.fursight.feature.logs.data.repository.Repository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.UUID

/**
 * Chat message data class for UI display.
 */
data class ChatMessage(
    val role: ChatRole,
    val text: String
)

enum class ChatRole {
    USER,
    AI,
}

/**
 * ViewModel for pet management and AI chat functionality.
 * Uses domain repositories via Koin injection.
 */
class AppViewModel(
    private val repository: Repository,
    private val petRepository: DomainPetRepository,
    private val phiRepository: PhiRepository
) : AndroidViewModel(Application()) {

    val state: StateFlow<AppState> = repository.state

    private val _chatMessages: MutableStateFlow<List<ChatMessage>> = MutableStateFlow(
        listOf(
            ChatMessage(
                role = ChatRole.AI,
                text = "Hi! I can provide general and safety-focused pet-care guidance. Choose one or more pets above, or ask in general mode."
            )
        )
    )
    val chatMessages: StateFlow<List<ChatMessage>> = _chatMessages.asStateFlow()

    private val _isAiLoading: MutableStateFlow<Boolean> = MutableStateFlow(false)
    val isAiLoading: StateFlow<Boolean> = _isAiLoading.asStateFlow()

    private val _errorMessage: MutableStateFlow<String?> = MutableStateFlow(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    fun clearErrorMessage() {
        _errorMessage.value = null
    }

    /**
     * Loads pets from Supabase for the current authenticated user.
     */
    fun loadPets() {
        viewModelScope.launch {
            try {
                val result = petRepository.getPetsForCurrentUser()
                result.onSuccess { pets ->
                    repository.setPets(pets)
                }
            } catch (e: Exception) {
                Log.e("AppViewModel", "Failed to load pets", e)
            }
        }
    }

    /**
     * Adds a new pet to Supabase and local state.
     */
    fun addPet(pet: Pet) {
        viewModelScope.launch {
            try {
                val result = petRepository.createPet(pet)
                result.onSuccess { createdPet ->
                    repository.addPet(createdPet)
                }
            } catch (e: Exception) {
                Log.e("AppViewModel", "Failed to add pet", e)
            }
        }
    }

    /**
     * Updates an existing pet in Supabase and local state.
     */
    fun updatePet(pet: Pet) {
        viewModelScope.launch {
            try {
                petRepository.updatePet(pet)
                repository.updatePet(pet)
            } catch (e: Exception) {
                Log.e("AppViewModel", "Failed to update pet", e)
            }
        }
    }

    /**
     * Deletes a pet from Supabase and local state.
     */
    fun deletePet(petId: String) {
        viewModelScope.launch {
            try {
                petRepository.deletePet(petId)
                repository.deletePet(petId)
            } catch (e: Exception) {
                Log.e("AppViewModel", "Failed to delete pet", e)
            }
        }
    }

    fun selectPet(petId: String) {
        repository.selectPet(petId)
    }

    fun upsertPet(pet: Pet) {
        val existingPet = state.value.pets.find { it.id == pet.id }
        if (existingPet != null) {
            updatePet(pet)
        } else {
            addPet(pet)
        }
    }

    fun addLog(petId: String, date: LocalDate, type: LogType, note: String) {
        val newLog = LogEntry(
            id = UUID.randomUUID().toString(),
            petId = petId,
            date = date,
            type = type,
            note = note
        )
        repository.addLog(newLog)
    }

    fun updateLog(updatedLog: LogEntry) {
        repository.updateLog(updatedLog)
    }

    fun deleteLog(logId: String) {
        repository.deleteLog(logId)
    }

    fun sendAiMessage(selectedPetIds: Set<String>, userMessage: String) {
        val trimmedMessage: String = userMessage.trim()
        if (trimmedMessage.isEmpty()) {
            return
        }

        _chatMessages.value = _chatMessages.value + ChatMessage(
            role = ChatRole.USER,
            text = trimmedMessage
        )

        viewModelScope.launch {
            _isAiLoading.value = true
            try {
                val currentState: AppState = state.value
                val selectedPets: List<Pet> = currentState.pets.filter { it.id in selectedPetIds }
                val relatedLogs: List<LogEntry> = currentState.logs

                val reply: String = phiRepository.generatePetCareReply(
                    selectedPets = selectedPets,
                    relatedLogs = relatedLogs,
                    userMessage = trimmedMessage
                )

                _chatMessages.value = _chatMessages.value + ChatMessage(
                    role = ChatRole.AI,
                    text = reply
                )
            } catch (exception: Exception) {
                _chatMessages.value = _chatMessages.value + ChatMessage(
                    role = ChatRole.AI,
                    text = "Error: ${exception.message ?: "Unknown error"}"
                )
            } finally {
                _isAiLoading.value = false
            }
        }
    }

    fun clearChat() {
        _chatMessages.value = listOf(
            ChatMessage(
                role = ChatRole.AI,
                text = "Hi! I can provide general and safety-focused pet-care guidance. Choose one or more pets above, or ask in general mode."
            )
        )
    }
}