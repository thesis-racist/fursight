package com.thesis.fursight.feature.users.domain.repository

import com.thesis.fursight.feature.users.domain.model.UserProfile
import kotlinx.coroutines.flow.Flow

interface UserProfileRepository {
    val profile: Flow<UserProfile?>

    suspend fun getUserProfile(userId: String): Result<UserProfile>
    suspend fun cacheUserProfile(profile: UserProfile)
    suspend fun clearCachedProfile()
    suspend fun upsertUserProfile(profile: UserProfile): Result<Unit>
    suspend fun updateDisplayName(userId: String, displayName: String): Result<Unit>
    suspend fun updateAvatarUrl(userId: String, avatarUrl: String): Result<Unit>
    suspend fun uploadAvatar(userId: String, imageUri: String): Result<String>
    suspend fun deleteAccount(): Result<Unit>
}
