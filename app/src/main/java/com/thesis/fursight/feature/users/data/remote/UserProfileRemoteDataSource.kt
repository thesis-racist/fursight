package com.thesis.fursight.feature.users.data.remote

import android.util.Log
import com.thesis.fursight.core.network.SupabaseClient
import com.thesis.fursight.feature.users.data.UserProfileRepository as LegacyUserProfileRepo
import com.thesis.fursight.feature.users.domain.model.UserProfileStore
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Data source for user profile operations against Supabase.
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
 * Remote data source for user profiles using Supabase.
 */
class UserProfileRemoteDataSource(
    private val legacyRepo: LegacyUserProfileRepo,
    private val localStore: UserProfileStore
) {
    suspend fun getUserProfile(userId: String): Result<com.thesis.fursight.feature.users.domain.model.UserProfile> {
        return legacyRepo.getUserProfile(userId)
    }

    suspend fun upsertUserProfile(profile: com.thesis.fursight.feature.users.domain.model.UserProfile): Result<Unit> {
        return legacyRepo.upsertUserProfile(profile)
    }

    suspend fun updateDisplayName(userId: String, displayName: String): Result<Unit> {
        return legacyRepo.updateDisplayName(userId, displayName)
    }

    suspend fun updateAvatarUrl(userId: String, avatarUrl: String): Result<Unit> {
        return legacyRepo.updateAvatarUrl(userId, avatarUrl)
    }

    suspend fun uploadAvatar(userId: String, imagePath: String): Result<String> {
        // The legacy implementation needs Context + Uri — this requires UI-layer involvement
        return Result.failure(Exception("Use legacy uploadAvatar with Context and Uri"))
    }

    fun saveLocalProfile(profile: com.thesis.fursight.feature.users.domain.model.UserProfile) {
        // Defer to local store asynchronously
    }
}