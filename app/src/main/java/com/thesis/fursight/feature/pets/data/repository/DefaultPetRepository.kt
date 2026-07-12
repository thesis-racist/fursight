package com.thesis.fursight.feature.pets.data.repository

import android.content.Context
import android.net.Uri
import com.thesis.fursight.feature.pets.data.datasource.PetLocalCache
import com.thesis.fursight.feature.pets.data.PetRepository as LegacyPetRepository
import com.thesis.fursight.feature.pets.domain.model.Pet
import com.thesis.fursight.feature.pets.domain.repository.PetRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Implementation of [PetRepository] combining Supabase persistence with local cache.
 * Wraps the existing [LegacyPetRepository] for Supabase operations
 * and uses [PetLocalCache] for in-memory state.
 */
class DefaultPetRepository(
    private val remoteDataSource: LegacyPetRepository,
    private val localCache: PetLocalCache
) : PetRepository {

    override suspend fun getPetsForCurrentUser(): Result<List<Pet>> {
        return remoteDataSource.getPetsForCurrentUser()
    }

    override suspend fun createPet(pet: Pet): Result<Pet> {
        val result = remoteDataSource.createPet(pet)
        return result.map { createdPet ->
            localCache.addPet(createdPet)
            createdPet
        }
    }

    override suspend fun createPetWithImage(pet: Pet, imagePath: String): Result<Pet> {
        return withContext(Dispatchers.IO) {
            Result.failure(Exception("Use createPetWithImage with Uri from UI layer instead"))
        }
    }

    suspend fun createPetWithImage(pet: Pet, imageUri: Uri, context: Context): Result<Pet> {
        val result = remoteDataSource.createPetWithImage(pet, imageUri, context)
        return result.map { createdPet ->
            localCache.addPet(createdPet)
            createdPet
        }
    }

    override suspend fun updatePet(pet: Pet): Result<Unit> {
        val result = remoteDataSource.updatePet(pet)
        return result.onSuccess { localCache.updatePet(pet) }
    }

    override suspend fun updatePetWithImage(
        pet: Pet,
        newImagePath: String?,
        oldImageUrl: String?
    ): Result<Unit> {
        return Result.failure(Exception("Use UI-layer overload for image updates"))
    }

    suspend fun updatePetWithImage(
        pet: Pet,
        newImageUri: Uri?,
        oldImageUrl: String?,
        context: Context
    ): Result<Unit> {
        val result = remoteDataSource.updatePetWithImage(pet, newImageUri, oldImageUrl, context)
        return result.onSuccess { localCache.updatePet(pet) }
    }

    override suspend fun deletePet(petId: String): Result<Unit> {
        val result = remoteDataSource.deletePet(petId)
        return result.onSuccess { localCache.deletePet(petId) }
    }

    override suspend fun deletePetWithImage(petId: String, imageUrl: String?): Result<Unit> {
        val result = remoteDataSource.deletePetWithImage(petId, imageUrl)
        return result.onSuccess { localCache.deletePet(petId) }
    }
}