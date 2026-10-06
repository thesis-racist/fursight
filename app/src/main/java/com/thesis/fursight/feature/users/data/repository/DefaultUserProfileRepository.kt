package com.thesis.fursight.feature.users.data.repository

import android.content.Context
import android.net.Uri
import com.thesis.fursight.feature.users.data.local.UserProfileStore
import com.thesis.fursight.feature.users.data.remote.SupabaseAccountDeletionDataSource
import com.thesis.fursight.feature.users.data.remote.SupabaseUserProfileDataSource
import com.thesis.fursight.feature.users.domain.model.UserProfile
import com.thesis.fursight.feature.users.domain.repository.UserProfileRepository
import kotlinx.coroutines.flow.Flow

class DefaultUserProfileRepository(
    private val context: Context,
    private val localStore: UserProfileStore,
    private val remoteDataSource: SupabaseUserProfileDataSource,
    private val accountDeletionDataSource: SupabaseAccountDeletionDataSource
) : UserProfileRepository {
    override val profile: Flow<UserProfile?> = localStore.userProfileFlow

    override suspend fun getUserProfile(userId: String): Result<UserProfile> =
        remoteDataSource.getUserProfile(userId).onSuccess { profile -> localStore.saveUserProfile(profile) }

    override suspend fun cacheUserProfile(profile: UserProfile) {
        localStore.saveUserProfile(profile)
    }

    override suspend fun clearCachedProfile() {
        localStore.clearUserProfile()
    }

    override suspend fun upsertUserProfile(profile: UserProfile): Result<Unit> =
        remoteDataSource.upsertUserProfile(profile).onSuccess { localStore.saveUserProfile(profile) }

    override suspend fun updateDisplayName(userId: String, displayName: String): Result<Unit> =
        remoteDataSource.updateDisplayName(userId, displayName)

    override suspend fun updateAvatarUrl(userId: String, avatarUrl: String): Result<Unit> =
        remoteDataSource.updateAvatarUrl(userId, avatarUrl)

    override suspend fun uploadAvatar(userId: String, imageUri: String): Result<String> =
        remoteDataSource.uploadAvatar(userId, Uri.parse(imageUri), context)

    override suspend fun deleteAccount(): Result<Unit> =
        accountDeletionDataSource.deleteAccount()
}
