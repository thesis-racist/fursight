package com.thesis.fursight.feature.users.data.repository

import android.content.Context
import android.net.Uri
import com.thesis.fursight.feature.users.data.UserProfileRepository as LegacyUserProfileRepo
import com.thesis.fursight.feature.auth.domain.model.AuthProvider
import com.thesis.fursight.feature.users.domain.model.UserProfile
import com.thesis.fursight.feature.users.domain.repository.UserProfileRepository
import com.thesis.fursight.feature.users.domain.model.UserProfile as LegacyUserProfile

/**
 * Implementation of [UserProfileRepository] using Supabase.
 * Handles profile operations with injected Application context for avatar uploads.
 */
class DefaultUserProfileRepository(
    private val context: Context,
    private val legacyRepo: LegacyUserProfileRepo
) : UserProfileRepository {

    override suspend fun getUserProfile(userId: String): Result<UserProfile> {
        return try {
            val legacyResult = legacyRepo.getUserProfile(userId)
            legacyResult.map { legacyProfile ->
                UserProfile(
                    id = legacyProfile.id,
                    displayName = legacyProfile.displayName,
                    avatarUrl = legacyProfile.avatarUrl,
                    email = legacyProfile.email,
                    authProvider = when (legacyProfile.authProvider) {
                        com.thesis.fursight.feature.auth.domain.model.AuthProvider.GOOGLE -> AuthProvider.GOOGLE
                        com.thesis.fursight.feature.auth.domain.model.AuthProvider.EMAIL -> AuthProvider.EMAIL
                    }
                )
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun upsertUserProfile(profile: UserProfile): Result<Unit> = runCatching {
        val legacyProfile = LegacyUserProfile(
            id = profile.id,
            displayName = profile.displayName,
            avatarUrl = profile.avatarUrl,
            email = profile.email,
            authProvider = when (profile.authProvider) {
                AuthProvider.GOOGLE -> com.thesis.fursight.feature.auth.domain.model.AuthProvider.GOOGLE
                AuthProvider.EMAIL -> com.thesis.fursight.feature.auth.domain.model.AuthProvider.EMAIL
            }
        )
        legacyRepo.upsertUserProfile(legacyProfile)
    }

    override suspend fun updateDisplayName(userId: String, displayName: String): Result<Unit> = runCatching {
        legacyRepo.updateDisplayName(userId, displayName)
    }

    override suspend fun updateAvatarUrl(userId: String, avatarUrl: String): Result<Unit> = runCatching {
        legacyRepo.updateAvatarUrl(userId, avatarUrl)
    }

    override suspend fun uploadAvatar(userId: String, imagePath: String): Result<String> {
        // Convert String path to Uri and call legacy implementation
        val uri = Uri.parse(imagePath)
        return try {
            legacyRepo.uploadAvatar(userId, uri, context)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override fun getCurrentUserId(): String? = legacyRepo.getCurrentUserInfo()?.id

    override fun isGoogleUser(): Boolean = legacyRepo.isGoogleUser()

    override fun getAuthProvider(): AuthProvider {
        return when (legacyRepo.getAuthProvider()) {
            com.thesis.fursight.feature.auth.domain.model.AuthProvider.GOOGLE -> AuthProvider.GOOGLE
            com.thesis.fursight.feature.auth.domain.model.AuthProvider.EMAIL -> AuthProvider.EMAIL
        }
    }
}