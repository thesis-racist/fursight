package com.thesis.fursight.feature.pets.domain.repository

import com.thesis.fursight.core.model.Pet
import kotlinx.coroutines.flow.StateFlow

/**
 * Repository interface for pet management operations.
 * Pure Kotlin — no Android framework dependencies.
 * Implementations handle platform-specific concerns.
 */
interface PetRepository {
    val pets: StateFlow<List<Pet>>
    val selectedPetId: StateFlow<String?>
    val lastActivePetId: StateFlow<String?>

    suspend fun getPetsForCurrentUser(): Result<List<Pet>>
    suspend fun createPet(pet: Pet): Result<Pet>
    suspend fun createPetWithImage(pet: Pet, imagePath: String): Result<Pet>
    suspend fun updatePet(pet: Pet): Result<Unit>
    suspend fun updatePetWithImage(
        pet: Pet,
        newImagePath: String? = null,
        oldImageUrl: String? = null
    ): Result<Unit>
    suspend fun deletePet(petId: String): Result<Unit>
    suspend fun deletePetWithImage(
        petId: String,
        imageUrl: String? = null
    ): Result<Unit>

    fun selectPet(petId: String)
}
