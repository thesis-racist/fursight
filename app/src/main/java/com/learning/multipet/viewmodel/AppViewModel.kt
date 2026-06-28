package com.learning.multipet.viewmodel

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.learning.multipet.ai.PhiRepository
import com.learning.multipet.data.AppState
import com.learning.multipet.data.LogEntry
import com.learning.multipet.data.LogType
import com.learning.multipet.data.Pet
import com.learning.multipet.data.PetRepository
import com.learning.multipet.data.Repository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate

data class ChatMessage(
    val role: ChatRole,
    val text: String
)

enum class ChatRole {
    USER,
    AI
}

class AppViewModel(app: Application) : AndroidViewModel(app) {

    private val repo: Repository = Repository()
    private val phiRepository: PhiRepository = PhiRepository()
    private val petRepository: PetRepository = PetRepository()

    val state: StateFlow<AppState> = repo.state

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

    private val _isLoading: MutableStateFlow<Boolean> = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _errorMessage: MutableStateFlow<String?> = MutableStateFlow(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    /**
     * Loads pets from Supabase for the current authenticated user.
     * Call this when the user signs in or on app startup.
     */
    fun loadPets() {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null

            val result = petRepository.getPetsForCurrentUser()
            result
                .onSuccess { pets ->
                    // Replace local state with pets from Supabase
                    repo.setPets(pets)
                }
                .onFailure { error ->
                    _errorMessage.value = "Failed to load pets. Please check your internet connection."
                }

            _isLoading.value = false
        }
    }

    /**
     * Adds a new pet to Supabase and local state.
     * If an image URI is provided, uploads the image first.
     */
    fun addPet(pet: Pet, imageUri: Uri? = null) {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null

            val result = if (imageUri != null) {
                val context = getApplication<Application>().applicationContext
                petRepository.createPetWithImage(pet, imageUri, context)
            } else {
                petRepository.createPet(pet)
            }

            result
                .onSuccess { createdPet ->
                    repo.addPet(createdPet)
                }
                .onFailure { error ->
                    _errorMessage.value = "Failed to add pet. Please check your internet connection."
                }

            _isLoading.value = false
        }
    }

    /**
     * Updates an existing pet in Supabase and local state.
     * Handles image upload if a new image URI is provided.
     */
    fun updatePet(pet: Pet, newImageUri: Uri? = null, oldImageUrl: String? = null) {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null

            val context = getApplication<Application>().applicationContext
            val result = petRepository.updatePetWithImage(pet, newImageUri, oldImageUrl, context)

            result
                .onSuccess {
                    repo.updatePet(pet.copy(imageUri = newImageUri?.toString() ?: pet.imageUri))
                }
                .onFailure { error ->
                    _errorMessage.value = "Failed to update pet. Please check your internet connection."
                }

            _isLoading.value = false
        }
    }

    /**
     * Deletes a pet from Supabase and local state.
     * Also cleans up the associated image if present.
     */
    fun deletePet(petId: String, imageUrl: String? = null) {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null

            val result = petRepository.deletePetWithImage(petId, imageUrl)

            result
                .onSuccess {
                    repo.deletePet(petId)
                }
                .onFailure { error ->
                    _errorMessage.value = "Failed to delete pet. Please check your internet connection."
                }

            _isLoading.value = false
        }
    }

    fun selectPet(petId: String) {
        repo.selectPet(petId)
    }

    fun upsertPet(pet: Pet, imageUri: Uri? = null, oldImageUrl: String? = null) {
        // Determine if this is a new pet or an update
        val existingPet = state.value.pets.find { it.id == pet.id }
        if (existingPet != null) {
            updatePet(pet, imageUri, oldImageUrl)
        } else {
            addPet(pet, imageUri)
        }
    }

    fun addLog(
        petId: String,
        date: LocalDate,
        type: LogType,
        note: String,
        createdAtMillis: Long = System.currentTimeMillis()
    ) {
        repo.addLog(
            LogEntry(
                petId = petId,
                date = date,
                type = type,
                note = note,
                createdAtMillis = createdAtMillis
            )
        )
    }

    fun updateLog(updatedLog: LogEntry) {
        repo.updateLog(updatedLog)
    }

    fun deleteLog(logId: String) {
        repo.deleteLog(logId)
    }

    fun sendAiMessage(
        selectedPetIds: Set<String>,
        userMessage: String
    ) {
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

                val relatedLogs: List<LogEntry> = if (selectedPets.isEmpty()) {
                    currentState.logs
                        .sortedByDescending { it.createdAtMillis }
                        .take(12)
                } else {
                    val selectedIds: Set<String> = selectedPets.map { it.id }.toSet()
                    currentState.logs
                        .filter { it.petId in selectedIds }
                        .sortedByDescending { it.createdAtMillis }
                        .take(12)
                }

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

    fun clearErrorMessage() {
        _errorMessage.value = null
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