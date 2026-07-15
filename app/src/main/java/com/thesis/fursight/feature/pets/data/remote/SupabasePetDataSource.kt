package com.thesis.fursight.feature.pets.data.remote

import android.content.Context
import android.net.Uri
import com.thesis.fursight.core.model.Pet
import com.thesis.fursight.core.network.SupabaseClient
import com.thesis.fursight.feature.pets.data.PetRow
import com.thesis.fursight.feature.pets.data.toPet
import com.thesis.fursight.feature.pets.data.toPetRow
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.storage.Storage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.Result.Companion.success


class SupabasePetDataSource(
    private val auth: Auth = SupabaseClient.auth,
    private val postgrest: Postgrest = SupabaseClient.postgrest,
    private val storage: Storage = SupabaseClient.storage
) {

    companion object {
        private const val BUCKET_NAME = "pet-images"
        private const val MAX_IMAGE_SIZE_MB = 5
    }


    internal fun getCurrentUserId(): String? {
        return auth.currentUserOrNull()?.id
    }


    suspend fun getPetsForCurrentUser(): Result<List<Pet>> = withContext(Dispatchers.IO) {
        try {
            val userId = getCurrentUserId()
                ?: return@withContext Result.failure(Exception("User not authenticated"))

            val rows = postgrest.from("pets")
                .select {
                    filter {
                        eq("user_id", userId)
                    }
                }
                .decodeList<PetRow>()

            val pets = rows.map { it.toPet() }
            success(pets)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }


    suspend fun createPet(pet: Pet): Result<Pet> = withContext(Dispatchers.IO) {
        try {
            val userId = getCurrentUserId()
                ?: return@withContext Result.failure(Exception("User not authenticated"))

            val row = pet.toPetRow(userId)

            postgrest.from("pets")
                .insert(row)

            success(pet)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }


    suspend fun createPetWithImage(
        pet: Pet,
        imageUri: Uri,
        context: Context
    ): Result<Pet> = withContext(Dispatchers.IO) {
        try {
            val userId = getCurrentUserId()
                ?: return@withContext Result.failure(Exception("User not authenticated"))


            val imageUrlResult = uploadPetImage(pet.id, userId, imageUri, context)
            val imageUrl = imageUrlResult.getOrElse {
                return@withContext Result.failure(it)
            }


            val petWithImage = pet.copy(imageUri = imageUrl)
            val row = petWithImage.toPetRow(userId)

            postgrest.from("pets")
                .insert(row)

            success(petWithImage)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }


    suspend fun updatePet(pet: Pet): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val userId = getCurrentUserId()
                ?: return@withContext Result.failure(Exception("User not authenticated"))

            val row = pet.toPetRow(userId)

            postgrest.from("pets")
                .update(row) {
                    filter {
                        eq("id", pet.id)
                        eq("user_id", userId)
                    }
                }

            success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }


    suspend fun updatePetWithImage(
        pet: Pet,
        newImageUri: Uri? = null,
        oldImageUrl: String? = null,
        context: Context
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val userId = getCurrentUserId()
                ?: return@withContext Result.failure(Exception("User not authenticated"))

            var updatedPet = pet


            if (newImageUri != null) {
                val imageUrlResult = uploadPetImage(pet.id, userId, newImageUri, context)
                val imageUrl = imageUrlResult.getOrElse {
                    return@withContext Result.failure(it)
                }
                updatedPet = pet.copy(imageUri = imageUrl)


                if (oldImageUrl != null && oldImageUrl != imageUrl) {
                    deletePetImage(oldImageUrl)
                }
            }

            val row = updatedPet.toPetRow(userId)

            postgrest.from("pets")
                .update(row) {
                    filter {
                        eq("id", pet.id)
                        eq("user_id", userId)
                    }
                }

            success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }


    suspend fun deletePet(petId: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val userId = getCurrentUserId()
                ?: return@withContext Result.failure(Exception("User not authenticated"))

            postgrest.from("pets")
                .delete {
                    filter {
                        eq("id", petId)
                        eq("user_id", userId)
                    }
                }

            success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }


    suspend fun deletePetWithImage(
        petId: String,
        imageUrl: String? = null
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val userId = getCurrentUserId()
                ?: return@withContext Result.failure(Exception("User not authenticated"))


            postgrest.from("pets")
                .delete {
                    filter {
                        eq("id", petId)
                        eq("user_id", userId)
                    }
                }


            if (imageUrl != null) {
                deletePetImage(imageUrl)
            }

            success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }


    suspend fun uploadPetImage(
        petId: String,
        userId: String,
        imageUri: Uri,
        context: Context
    ): Result<String> = withContext(Dispatchers.IO) {
        try {

            val timestamp = System.currentTimeMillis()
            val fileName = "${petId}_${timestamp}.jpg"
            val path = "${userId}/${fileName}"


            val inputStream = context.contentResolver.openInputStream(imageUri)
                ?: return@withContext Result.failure(Exception("Could not open image"))

            val imageBytes = inputStream.use { it.readBytes() }


            val sizeInMB = imageBytes.size / (1024.0 * 1024.0)
            if (sizeInMB > MAX_IMAGE_SIZE_MB) {
                return@withContext Result.failure(
                    Exception("Image too large. Maximum size is ${MAX_IMAGE_SIZE_MB}MB")
                )
            }


            val bucket = storage.from(BUCKET_NAME)
            bucket.upload(path, imageBytes)


            val publicUrl = bucket.publicUrl(path)

            success(publicUrl)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }


    suspend fun deletePetImage(imageUrl: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {

            val path = imageUrl.substringAfter("/public/${BUCKET_NAME}/")
                .takeIf { it.isNotBlank() }
                ?: return@withContext Result.failure(Exception("Invalid image URL"))

            storage.from(BUCKET_NAME).delete(path)
            success(Unit)
        } catch (e: Exception) {

            success(Unit)
        }
    }
}
