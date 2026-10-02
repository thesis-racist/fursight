package com.thesis.fursight.feature.pets.data.remote

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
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
import java.io.ByteArrayOutputStream


class SupabasePetDataSource(
    private val auth: Auth = SupabaseClient.auth,
    private val postgrest: Postgrest = SupabaseClient.postgrest,
    private val storage: Storage = SupabaseClient.storage
) {

    companion object {
        private const val BUCKET_NAME = "pet-images"
        private const val MAX_IMAGE_BYTES = 1_900_000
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

            postgrest.from("pets").insert(row)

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

            try {
                postgrest.from("pets").insert(row)
            } catch (e: Exception) {
                deletePetImage(imageUrl)
                throw e
            }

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


            }

            val row = updatedPet.toPetRow(userId)

            try {
                postgrest.from("pets")
                    .update(row) {
                        filter {
                            eq("id", pet.id)
                            eq("user_id", userId)
                        }
                    }
            } catch (e: Exception) {
                if (updatedPet.imageUri != pet.imageUri) {
                    updatedPet.imageUri?.let { deletePetImage(it) }
                }
                throw e
            }
            if (oldImageUrl != null && oldImageUrl != updatedPet.imageUri) {
                deletePetImage(oldImageUrl)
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


            val imageBytes = encodePetPhoto(context, imageUri)


            val bucket = storage.from(BUCKET_NAME)
            bucket.upload(path, imageBytes)


            val publicUrl = bucket.publicUrl(path)

            success(publicUrl)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun encodePetPhoto(context: Context, uri: Uri): ByteArray {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        val boundsStream = resolver.openInputStream(uri) ?: error("Could not open photo")
        boundsStream.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) error("Could not read photo")
        val sample = generateSequence(1) { it * 2 }
            .first { maxOf(bounds.outWidth, bounds.outHeight) / it <= 1600 }
        val decoded = resolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
        } ?: error("Could not read photo")
        val orientation = resolver.openInputStream(uri)?.use {
            ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
        } ?: ExifInterface.ORIENTATION_NORMAL
        val degrees = when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> 0f
        }
        val image = if (degrees == 0f) decoded else {
            Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, Matrix().apply {
                postRotate(degrees)
            }, true).also { decoded.recycle() }
        }
        try {
            var quality = 86
            var bytes: ByteArray
            do {
                val output = ByteArrayOutputStream()
                image.compress(Bitmap.CompressFormat.JPEG, quality, output)
                bytes = output.toByteArray()
                quality -= 12
            } while (bytes.size > MAX_IMAGE_BYTES && quality >= 38)
            if (bytes.size > MAX_IMAGE_BYTES) error("Photo is too large. Choose a smaller image.")
            return bytes
        } finally {
            image.recycle()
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
