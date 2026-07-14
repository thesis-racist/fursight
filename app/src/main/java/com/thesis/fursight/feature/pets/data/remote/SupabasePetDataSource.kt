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

/**
 * Repository for managing pet profile data with Supabase Database and Storage.
 *
 * This class handles:
 * - CRUD operations on the pets table with Row Level Security (RLS)
 * - Pet image uploads to Supabase Storage
 * - User isolation: users can only access their own pets via RLS policies
 *
 * All database operations require an authenticated user. The RLS policies in Supabase
 * enforce that users can only view, insert, update, or delete their own pet records.
 *
 * @param auth The Supabase Auth instance for accessing current user info
 * @param postgrest The Supabase Postgrest client for database operations
 * @param storage The Supabase Storage client for image uploads
 */
class SupabasePetDataSource(
    private val auth: Auth = SupabaseClient.auth,
    private val postgrest: Postgrest = SupabaseClient.postgrest,
    private val storage: Storage = SupabaseClient.storage
) {

    companion object {
        private const val BUCKET_NAME = "pet-images"
        private const val MAX_IMAGE_SIZE_MB = 5
    }

    /**
     * Gets the current authenticated user's ID.
     * Internal for testability.
     *
     * @return The user ID if authenticated, null otherwise
     */
    internal fun getCurrentUserId(): String? {
        return auth.currentUserOrNull()?.id
    }

    /**
     * Fetches all pets belonging to the current authenticated user.
     *
     * RLS Policy: Only returns pets where user_id matches the authenticated user.
     *
     * @return Result containing list of pets on success, or failure exception
     */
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

    /**
     * Creates a new pet in the database for the current user.
     *
     * RLS Policy: Insert only allowed when user_id matches authenticated user.
     * The pet ID from the local model is preserved.
     *
     * @param pet The pet to create (ID is preserved, user_id is assigned)
     * @return Result containing the created pet on success
     */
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

    /**
     * Creates a new pet with an image upload.
     *
     * First uploads the image to Storage, then creates the pet record
     * with the returned image URL.
     *
     * @param pet The pet to create
     * @param imageUri Local URI of the pet image to upload
     * @param context Context for accessing content resolver
     * @return Result containing the created pet with image URL on success
     */
    suspend fun createPetWithImage(
        pet: Pet,
        imageUri: Uri,
        context: Context
    ): Result<Pet> = withContext(Dispatchers.IO) {
        try {
            val userId = getCurrentUserId()
                ?: return@withContext Result.failure(Exception("User not authenticated"))

            // Upload image first
            val imageUrlResult = uploadPetImage(pet.id, userId, imageUri, context)
            val imageUrl = imageUrlResult.getOrElse {
                return@withContext Result.failure(it)
            }

            // Create pet with image URL
            val petWithImage = pet.copy(imageUri = imageUrl)
            val row = petWithImage.toPetRow(userId)

            postgrest.from("pets")
                .insert(row)

            success(petWithImage)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Updates an existing pet in the database.
     *
     * RLS Policy: Update only allowed when user_id matches authenticated user.
     *
     * @param pet The pet with updated fields
     * @return Result indicating success or failure
     */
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

    /**
     * Updates a pet and handles image changes.
     *
     * If a new image URI is provided (local file), uploads it to Storage.
     * If the image URL is different from the existing one, deletes the old image.
     *
     * @param pet The pet with potentially updated image
     * @param newImageUri Optional new local image URI to upload
     * @param oldImageUrl Optional previous image URL to delete
     * @param context Context for accessing content resolver
     * @return Result indicating success or failure
     */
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

            // Handle image upload if new local image provided
            if (newImageUri != null) {
                val imageUrlResult = uploadPetImage(pet.id, userId, newImageUri, context)
                val imageUrl = imageUrlResult.getOrElse {
                    return@withContext Result.failure(it)
                }
                updatedPet = pet.copy(imageUri = imageUrl)

                // Delete old image if it exists and is different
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

    /**
     * Deletes a pet from the database.
     *
     * RLS Policy: Delete only allowed when user_id matches authenticated user.
     *
     * @param petId The ID of the pet to delete
     * @return Result indicating success or failure
     */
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

    /**
     * Deletes a pet and its associated image from Storage.
     *
     * First deletes the database record, then cleans up the image file.
     *
     * @param petId The ID of the pet to delete
     * @param imageUrl Optional image URL to delete from Storage
     * @return Result indicating success or failure
     */
    suspend fun deletePetWithImage(
        petId: String,
        imageUrl: String? = null
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val userId = getCurrentUserId()
                ?: return@withContext Result.failure(Exception("User not authenticated"))

            // Delete pet record first
            postgrest.from("pets")
                .delete {
                    filter {
                        eq("id", petId)
                        eq("user_id", userId)
                    }
                }

            // Clean up image if exists
            if (imageUrl != null) {
                deletePetImage(imageUrl)
            }

            success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Uploads a pet image to Supabase Storage and returns the public URL.
     *
     * Reuses the same pattern as UserProfileRepository.uploadAvatar().
     * The image is stored in the "pet-images" bucket with a filename pattern of:
     * {user_id}/{pet_id}_{timestamp}.jpg
     *
     * Storage RLS Policy: Users can only upload to paths starting with their user_id.
     *
     * @param petId The pet's ID for organizing the file
     * @param userId The user's ID for the storage path and RLS
     * @param imageUri The local image URI to upload
     * @param context Context for accessing content resolver
     * @return Result containing the public URL of the uploaded image
     */
    suspend fun uploadPetImage(
        petId: String,
        userId: String,
        imageUri: Uri,
        context: Context
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            // Generate unique filename with user folder for RLS
            val timestamp = System.currentTimeMillis()
            val fileName = "${petId}_${timestamp}.jpg"
            val path = "${userId}/${fileName}"

            // Read image bytes
            val inputStream = context.contentResolver.openInputStream(imageUri)
                ?: return@withContext Result.failure(Exception("Could not open image"))

            val imageBytes = inputStream.use { it.readBytes() }

            // Validate size (≤5MB)
            val sizeInMB = imageBytes.size / (1024.0 * 1024.0)
            if (sizeInMB > MAX_IMAGE_SIZE_MB) {
                return@withContext Result.failure(
                    Exception("Image too large. Maximum size is ${MAX_IMAGE_SIZE_MB}MB")
                )
            }

            // Upload to Supabase Storage
            val bucket = storage.from(BUCKET_NAME)
            bucket.upload(path, imageBytes)

            // Get public URL
            val publicUrl = bucket.publicUrl(path)

            success(publicUrl)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Deletes a pet image from Supabase Storage.
     *
     * Storage RLS Policy: Users can only delete files in paths starting with their user_id.
     *
     * @param imageUrl The public URL of the image to delete
     * @return Result indicating success or failure
     */
    suspend fun deletePetImage(imageUrl: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            // Extract path from URL
            val path = imageUrl.substringAfter("/public/${BUCKET_NAME}/")
                .takeIf { it.isNotBlank() }
                ?: return@withContext Result.failure(Exception("Invalid image URL"))

            storage.from(BUCKET_NAME).delete(path)
            success(Unit)
        } catch (e: Exception) {
            // Don't fail if image doesn't exist (already deleted), but log for debugging
            success(Unit)
        }
    }
}
