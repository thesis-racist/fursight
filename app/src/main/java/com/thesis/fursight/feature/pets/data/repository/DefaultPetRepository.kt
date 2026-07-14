package com.thesis.fursight.feature.pets.data.repository

import android.content.Context
import android.net.Uri
import com.thesis.fursight.core.model.Pet
import com.thesis.fursight.feature.pets.data.local.PetLocalCache
import com.thesis.fursight.feature.pets.data.remote.SupabasePetDataSource
import com.thesis.fursight.feature.pets.domain.repository.PetRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext

/**
 * Implementation of [PetRepository] combining Supabase persistence with local cache.
 */
class DefaultPetRepository(
    private val remoteDataSource: SupabasePetDataSource,
    private val localCache: PetLocalCache
) : PetRepository {

    override val pets: StateFlow<List<Pet>> = localCache.pets
    override val selectedPetId: StateFlow<String?> = localCache.selectedPetId
    override val lastActivePetId: StateFlow<String?> = localCache.lastActivePetId

    override suspend fun getPetsForCurrentUser(): Result<List<Pet>> {
        return remoteDataSource
            .getPetsForCurrentUser()
            .onSuccess(localCache::setPets)
    }

    override suspend fun createPet(pet: Pet): Result<Pet> {
        return remoteDataSource
            .createPet(pet)
            .onSuccess(localCache::addPet)
    }

    override suspend fun createPetWithImage(
        pet: Pet,
        imagePath: String
    ): Result<Pet> {
        return withContext(Dispatchers.IO) {
            Result.failure(
                IllegalStateException(
                    "String image paths are not supported by the Android data source"
                )
            )
        }
    }

    suspend fun createPetWithImage(
        pet: Pet,
        imageUri: Uri,
        context: Context
    ): Result<Pet> {
        return remoteDataSource.createPetWithImage(
            pet = pet,
            imageUri = imageUri,
            context = context
        ).onSuccess(localCache::addPet)
    }

    override suspend fun updatePet(pet: Pet): Result<Unit> {
        return remoteDataSource.updatePet(pet)
            .onSuccess { localCache.updatePet(pet) }
    }

    override suspend fun updatePetWithImage(
        pet: Pet,
        newImagePath: String?,
        oldImageUrl: String?
    ): Result<Unit> {
        return Result.failure(
            IllegalStateException(
                "String image paths are not supported by the Android data source"
            )
        )
    }

    suspend fun updatePetWithImage(
        pet: Pet,
        newImageUri: Uri?,
        oldImageUrl: String?,
        context: Context
    ): Result<Unit> {
        return remoteDataSource.updatePetWithImage(
            pet = pet,
            newImageUri = newImageUri,
            oldImageUrl = oldImageUrl,
            context = context
        ).onSuccess { localCache.updatePet(pet) }
    }

    override suspend fun deletePet(petId: String): Result<Unit> {
        return remoteDataSource.deletePet(petId)
            .onSuccess { localCache.deletePet(petId) }
    }

    override suspend fun deletePetWithImage(
        petId: String,
        imageUrl: String?
    ): Result<Unit> {
        return remoteDataSource.deletePetWithImage(
            petId = petId,
            imageUrl = imageUrl
        ).onSuccess { localCache.deletePet(petId) }
    }

    override fun selectPet(petId: String) {
        localCache.selectPet(petId)
    }
}
