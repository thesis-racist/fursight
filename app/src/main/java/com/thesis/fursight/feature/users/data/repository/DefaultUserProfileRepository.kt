package com.thesis.fursight.feature.users.data.repository

import android.content.Context
import android.net.Uri
import com.thesis.fursight.feature.auth.domain.model.AuthProvider
import com.thesis.fursight.feature.users.domain.model.UserProfile
import com.thesis.fursight.feature.users.domain.repository.UserProfileRepository
import com.thesis.fursight.feature.users.data.UserProfileRepository as LegacyUserProfileRepository

class DefaultUserProfileRepository(
    private val context: Context,
    private val legacyRepository: LegacyUserProfileRepository
) : UserProfileRepository {

    override suspend fun getUserProfile(
        userId: String
    ): Result<UserProfile> {
        return legacyRepository.getUserProfile(userId)
    }

    override suspend fun upsertUserProfile(
        profile: UserProfile
    ): Result<Unit> {
        return legacyRepository.upsertUserProfile(profile)
    }

    override suspend fun updateDisplayName(
        userId: String,
        displayName: String
    ): Result<Unit> {
        return legacyRepository.updateDisplayName(
            userId = userId,
            displayName = displayName
        )
    }

    override suspend fun updateAvatarUrl(
        userId: String,
        avatarUrl: String
    ): Result<Unit> {
        return legacyRepository.updateAvatarUrl(
            userId = userId,
            avatarUrl = avatarUrl
        )
    }

    override suspend fun uploadAvatar(
        userId: String,
        imageUri: Uri,
        imagePath: Context?
    ): Result<String> {
        return legacyRepository.uploadAvatar(
            userId = userId,
            imageUri = imageUri,
            context = imagePath ?: context
        )
    }

    override fun getCurrentUserId(): String? {
        return legacyRepository.getCurrentUserInfo()?.id
    }

    override fun isGoogleUser(): Boolean {
        return legacyRepository.isGoogleUser()
    }

    override fun getAuthProvider(): AuthProvider {
        return legacyRepository.getAuthProvider()
    }
}