package com.thesis.fursight.feature.users.data.remote

import android.content.Context
import android.net.Uri
import com.thesis.fursight.core.network.SupabaseClient
import com.thesis.fursight.feature.users.domain.model.UserProfile
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.user.UserInfo
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.storage.Storage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import com.thesis.fursight.core.model.AuthProvider as DomainAuthProvider
import com.thesis.fursight.feature.users.domain.model.UserProfile as DomainUserProfile

/**
 * Serializable data class representing a user profile row in Supabase Database.
 * Maps to the "user_profiles" table schema.
 */
@Serializable
data class UserProfileRow(
    val id: String,
    val email: String? = null,
    @SerialName("display_name")
    val displayName: String? = null,
    @SerialName("avatar_url")
    val avatarUrl: String? = null,
    @SerialName("created_at")
    val createdAt: String? = null,
    @SerialName("updated_at")
    val updatedAt: String? = null
)

/**
 * Repository for managing user profile data with Supabase Database and Storage.
 *
 * This class handles:
 * - CRUD operations on the user_profiles table
 * - Avatar image uploads to Supabase Storage
 * - Retrieving user info from Supabase Auth metadata
 *
 * @param auth The Supabase Auth instance for accessing current user info
 * @param postgrest The Supabase Postgrest client for database operations
 * @param storage The Supabase Storage client for file uploads
 */
class SupabaseUserProfileDataSource(
    private val auth: Auth = SupabaseClient.auth,
    private val postgrest: Postgrest = SupabaseClient.postgrest,
    private val storage: Storage = SupabaseClient.storage
) {

    companion object {
        private const val BUCKET_NAME = "avatars"
        private const val MAX_IMAGE_SIZE_MB = 5
    }

    /**
     * Gets the current authenticated user's information from Supabase Auth.
     *
     * @return UserInfo if a user is authenticated, null otherwise
     */
    fun getCurrentUserInfo(): UserInfo? {
        return auth.currentUserOrNull()
    }

    /**
     * Checks if the current user signed in via Google.
     *
     * @return true if the user has a Google provider identity
     */
    fun isGoogleUser(): Boolean {
        val user = auth.currentUserOrNull() ?: return false
        val identities = user.identities ?: return false
        return identities.any { it.provider == "google" }
    }

    /**
     * Determines the authentication provider for the current user.
     *
     * @return AuthProvider.GOOGLE if Google sign-in, AuthProvider.EMAIL otherwise
     */
    fun getAuthProvider(): DomainAuthProvider {
        return if (isGoogleUser()) {
            DomainAuthProvider.GOOGLE
        } else {
            DomainAuthProvider.EMAIL
        }
    }

    /**
     * Fetches the user profile from Supabase Database.
     * For Google users, falls back to auth metadata if database fields are NULL.
     * Creates a default profile if none exists.
     *
     * @param userId The user's UUID
     * @return Result containing the UserProfile, or failure if database error
     */
    suspend fun getUserProfile(userId: String): Result<DomainUserProfile> {
        return try {
            // Query user profile from database using eq filter
            val row = postgrest.from("user_profiles")
                .select {
                    filter {
                        eq("id", userId)
                    }
                }
                .decodeSingleOrNull<UserProfileRow>()

            val user = getCurrentUserInfo()
            val provider = getAuthProvider()

            val profile = if (row != null) {
                // Profile exists in database - merge with auth metadata for Google users
                if (provider == DomainAuthProvider.GOOGLE) {
                    // For Google users, use database values if present, otherwise fall back to auth metadata
                    val metadata = user?.userMetadata
                    val dbDisplayName = row.displayName
                    val dbAvatarUrl = row.avatarUrl

                    // Helper function to safely get string value from metadata
                    fun getMetadataString(key: String): String? {
                        return metadata?.get(key)?.toString()?.removeSurrounding("\"")
                    }

                    // If database has NULL display_name, try to get from auth metadata
                    val effectiveDisplayName = dbDisplayName
                        ?: getMetadataString("full_name")
                        ?: getMetadataString("name")
                        ?: getMetadataString("user_name")

                    // If database has NULL avatar_url, try to get from auth metadata
                    val effectiveAvatarUrl = dbAvatarUrl
                        ?: getMetadataString("avatar_url")
                        ?: getMetadataString("picture")

                    DomainUserProfile(
                        id = row.id,
                        displayName = effectiveDisplayName,
                        avatarUrl = effectiveAvatarUrl,
                        email = user?.email,
                        authProvider = provider
                    )
                } else {
                    // For email users, use database values directly
                    DomainUserProfile(
                        id = row.id,
                        displayName = row.displayName,
                        avatarUrl = row.avatarUrl,
                        email = user?.email,
                        authProvider = provider
                    )
                }
            } else {
                // No profile in database - create from auth metadata
                createProfileFromAuth(userId, user)
            }

            Result.success(profile)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Creates or updates the user profile in Supabase Database.
     *
     * @param profile The user profile to upsert
     * @return Result indicating success or failure
     */
    suspend fun upsertUserProfile(profile: DomainUserProfile): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val row = UserProfileRow(
                id = profile.id,
                email = profile.email,
                displayName = profile.displayName,
                avatarUrl = profile.avatarUrl
            )

            postgrest.from("user_profiles")
                .upsert(row)

            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Updates only the display name for the user.
     *
     * @param userId The user's UUID
     * @param displayName The new display name
     * @return Result indicating success or failure
     */
    suspend fun updateDisplayName(userId: String, displayName: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            postgrest.from("user_profiles")
                .update({
                    set("display_name", displayName)
                }) {
                    filter {
                        eq("id", userId)
                    }
                }

            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Updates only the avatar URL for the user.
     *
     * @param userId The user's UUID
     * @param avatarUrl The new avatar URL
     * @return Result indicating success or failure
     */
    suspend fun updateAvatarUrl(userId: String, avatarUrl: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            postgrest.from("user_profiles")
                .update({
                    set("avatar_url", avatarUrl)
                }) {
                    filter {
                        eq("id", userId)
                    }
                }

            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Uploads an avatar image to Supabase Storage and returns the public URL.
     *
     * The image is stored in the "avatars" bucket with a filename pattern of:
     * {user_id}_{timestamp}.jpg
     *
     * @param userId The user's UUID
     * @param imageUri The local image URI to upload
     * @param context Context for accessing content resolver
     * @return Result containing the public URL of the uploaded image
     */
    suspend fun uploadAvatar(
        userId: String,
        imageUri: Uri,
        context: Context
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            // Generate unique filename
            val timestamp = System.currentTimeMillis()
            val fileName = "${userId}_${timestamp}.jpg"
            // Path inside the bucket - do not include "public/avatars/" prefix
            // The bucket name is "avatars" and the path should just be the filename
            val path = fileName

            // Read image bytes
            val inputStream = context.contentResolver.openInputStream(imageUri)
                ?: return@withContext Result.failure(Exception("Could not open image"))

            val imageBytes = inputStream.use { it.readBytes() }

            // Validate size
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

            Result.success(publicUrl)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Deletes an avatar from Supabase Storage.
     *
     * @param avatarUrl The public URL of the avatar to delete
     * @return Result indicating success or failure
     */
    suspend fun deleteAvatar(avatarUrl: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            // Extract path from URL
            val path = avatarUrl.substringAfter("/public/avatars/")
                .takeIf { it.isNotBlank() }
                ?: return@withContext Result.failure(Exception("Invalid avatar URL"))

            storage.from(BUCKET_NAME).delete("public/avatars/$path")
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Creates a UserProfile from Supabase Auth user metadata.
     * Used when no profile exists in the database yet.
     *
     * @param userId The user's UUID
     * @param user The Supabase Auth UserInfo (may be null)
     * @return A UserProfile populated from auth metadata
     */
    private fun createProfileFromAuth(userId: String, user: UserInfo?): DomainUserProfile {
        val provider = getAuthProvider()
        val metadata = user?.userMetadata

        // Helper function to safely get string value from metadata
        fun getMetadataString(key: String): String? {
            return metadata?.get(key)?.toString()?.removeSurrounding("\"")
        }

        // For Google users, extract name and avatar from user metadata
        val displayName = when (provider) {
            DomainAuthProvider.GOOGLE -> {
                // Try multiple possible field names for Google profile data
                getMetadataString("full_name")
                    ?: getMetadataString("name")
                    ?: getMetadataString("user_name")
            }
            DomainAuthProvider.EMAIL -> null // Email users start with default "Pet Owner"
        }

        val avatarUrl = when (provider) {
            DomainAuthProvider.GOOGLE -> getMetadataString("avatar_url") ?: getMetadataString("picture")
            DomainAuthProvider.EMAIL -> null
        }

        return UserProfile(
            id = userId,
            displayName = displayName,
            avatarUrl = avatarUrl,
            email = user?.email,
            authProvider = provider
        )
    }
}
