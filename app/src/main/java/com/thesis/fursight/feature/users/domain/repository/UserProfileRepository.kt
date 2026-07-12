package com.thesis.fursight.feature.users.domain.repository

import com.thesis.fursight.feature.users.domain.model.UserProfile
import com.thesis.fursight.feature.auth.domain.model.AuthProvider

/**
 * Repository interface for user profile operations.
 * Pure Kotlin — implementations reside in the data layer.
 */
interface UserProfileRepository {
    suspend fun getUserProfile(userId: String): Result<UserProfile>
    suspend fun upsertUserProfile(profile: UserProfile): Result<Unit>
    suspend fun updateDisplayName(userId: String, displayName: String): Result<Unit>
    suspend fun updateAvatarUrl(userId: String, avatarUrl: String): Result<Unit>
    suspend fun uploadAvatar(userId: String, imagePath: String): Result<String>
    fun getCurrentUserId(): String?
    fun isGoogleUser(): Boolean
    fun getAuthProvider(): AuthProvider
}