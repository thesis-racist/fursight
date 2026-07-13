package com.thesis.fursight.core.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.thesis.fursight.feature.chatbot.data.repository.LegacyPhiRepository
import com.thesis.fursight.feature.chatbot.domain.model.ChatMessage
import com.thesis.fursight.feature.chatbot.domain.model.ChatRole
import com.thesis.fursight.feature.logs.data.repository.AppState
import com.thesis.fursight.feature.logs.data.repository.Repository
import com.thesis.fursight.feature.logs.domain.model.LogEntry
import com.thesis.fursight.feature.logs.domain.model.LogType
import com.thesis.fursight.feature.pets.data.PetRepository
import com.thesis.fursight.feature.pets.domain.model.Pet
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.UUID

class AppViewModel(
    application: Application,
    private val repository: Repository,
    private val petRepository: PetRepository,
    private val phiRepository: LegacyPhiRepository
) : AndroidViewModel(application) {

    val state: StateFlow<AppState> = repository.state

    private val _chatMessages = MutableStateFlow(
        listOf(
            ChatMessage(
                role = ChatRole.AI,
                text = "Hi! I can provide general and safety-focused pet-care guidance. Choose one or more pets above, or ask in general mode."
            )
        )
    )
    val chatMessages: StateFlow<List<ChatMessage>> = _chatMessages.asStateFlow()

    private val _isAiLoading = MutableStateFlow(false)
    val isAiLoading: StateFlow<Boolean> = _isAiLoading.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    fun clearErrorMessage() {
        _errorMessage.value = null
    }

    fun loadPets() {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null

            petRepository.getPetsForCurrentUser()
                .onSuccess { pets ->
                    repository.setPets(pets)
                }
                .onFailure {
                    _errorMessage.value =
                        "Failed to load pets. Please check your internet connection."
                }

            _isLoading.value = false
        }
    }

    fun addPet(pet: Pet, imageUri: Uri? = null) {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null

            val result = if (imageUri != null) {
                petRepository.createPetWithImage(
                    pet = pet,
                    imageUri = imageUri,
                    context = getApplication<Application>().applicationContext
                )
            } else {
                petRepository.createPet(pet)
            }

            result
                .onSuccess { createdPet ->
                    repository.addPet(createdPet)
                }
                .onFailure {
                    _errorMessage.value =
                        "Failed to add pet. Please check your internet connection."
                }

            _isLoading.value = false
        }
    }

    fun updatePet(pet: Pet, newImageUri: Uri? = null, oldImageUrl: String? = null) {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null

            val result = petRepository.updatePetWithImage(
                pet = pet,
                newImageUri = newImageUri,
                oldImageUrl = oldImageUrl,
                context = getApplication<Application>().applicationContext
            )

            result
                .onSuccess {
                    repository.updatePet(
                        pet.copy(
                            imageUri = newImageUri?.toString() ?: pet.imageUri
                        )
                    )
                }
                .onFailure {
                    _errorMessage.value =
                        "Failed to update pet. Please check your internet connection."
                }
        }
    }

    fun deletePet(petId: String, imageUrl: String? = null) {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null

            petRepository.deletePetWithImage(
                petId = petId,
                imageUrl = imageUrl
            )
                .onSuccess {
                    repository.deletePet(petId)
                }
                .onFailure {
                    _errorMessage.value =
                        "Failed to delete pet. Please check your internet connection."
                }

            _isLoading.value = false
        }
    }

    fun selectPet(petId: String) {
        repository.selectPet(petId)
    }

    fun upsertPet(pet: Pet, imageUri: Uri? = null, oldImageUrl: String? = null) {
        val existingPet = state.value.pets.find { it.id == pet.id }

        if (existingPet != null) {
            updatePet(
                pet = pet,
                newImageUri = imageUri,
                oldImageUrl = oldImageUrl
            )
        } else {
            addPet(
                pet = pet,
                imageUri = imageUri
            )
        }
    }

    fun addLog(
        petId: String,
        date: LocalDate,
        type: LogType,
        note: String,
        createdAtMillis: Long = System.currentTimeMillis()
    ) {
        repository.addLog(
            LogEntry(
                id = UUID.randomUUID().toString(),
                petId = petId,
                date = date,
                type = type,
                note = note,
                createdAtMillis = createdAtMillis
            )
        )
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

        _chatMessages.value += ChatMessage(
            role = ChatRole.USER,
            text = trimmedMessage
        )

        viewModelScope.launch {
            _isAiLoading.value = true

            try {
                val currentState = state.value
                val selectedPets = currentState.pets.filter {
                    it.id in selectedPetIds
                }

                val relatedLogs = if (selectedPets.isEmpty()) {
                    currentState.logs
                        .sortedByDescending { it.createdAtMillis }
                        .take(12)
                } else {
                    val selectedIds = selectedPets
                        .map { it.id }
                        .toSet()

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

                _chatMessages.value += ChatMessage(
                    role = ChatRole.AI,
                    text = reply
                )
            } catch (exception: Exception) {
                _chatMessages.value += ChatMessage(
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