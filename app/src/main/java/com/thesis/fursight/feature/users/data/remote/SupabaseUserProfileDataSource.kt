package com.thesis.fursight.feature.users.data.remote

import android.content.Context
import android.net.Uri
import com.thesis.fursight.core.util.encodePhotoAsJpeg
import com.thesis.fursight.feature.users.domain.model.AuthProvider as DomainAuthProvider
import com.thesis.fursight.core.network.SupabaseClient
import com.thesis.fursight.feature.users.domain.model.UserProfile as DomainUserProfile
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.user.UserInfo
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.storage.Storage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject

@Serializable
data class UserProfileRow(
    val id: String,
    val email: String? = null,
    @SerialName("display_name")
    val displayName: String? = null,
    @SerialName("avatar_url")
    val avatarUrl: String? = null,
    @SerialName("auth_provider")
    val authProvider: String? = null,
    @SerialName("created_at")
    val createdAt: String? = null,
    @SerialName("updated_at")
    val updatedAt: String? = null
)

@Serializable
internal data class UpsertOwnUserProfileParameters(
    @SerialName("p_display_name")
    val displayName: String?,
    @SerialName("p_avatar_url")
    val avatarUrl: String?
)

class SupabaseUserProfileDataSource(
    private val auth: Auth = SupabaseClient.auth,
    private val postgrest: Postgrest = SupabaseClient.postgrest,
    private val storage: Storage = SupabaseClient.storage
) {
    companion object {
        private const val BUCKET_NAME = "avatars"
        /** Under the bucket's 2 MiB limit, same as pet and Passport photos. */
        private const val MAX_AVATAR_BYTES = 1_900_000
        private const val AVATAR_MAX_DIMENSION = 1024
    }

    fun getCurrentUserInfo(): UserInfo? {
        return auth.currentUserOrNull()
    }

    fun isGoogleUser(): Boolean {
        val user = auth.currentUserOrNull() ?: return false
        val identities = user.identities ?: return false
        return identities.any { it.provider == "google" }
    }

    fun getAuthProvider(): DomainAuthProvider {
        return if (isGoogleUser()) {
            DomainAuthProvider.GOOGLE
        } else {
            DomainAuthProvider.EMAIL
        }
    }

    suspend fun getUserProfile(userId: String): Result<DomainUserProfile> {
        return try {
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
                if (provider == DomainAuthProvider.GOOGLE) {
                    val metadata = user?.userMetadata
                    val dbDisplayName = row.displayName
                    val dbAvatarUrl = row.avatarUrl

                    fun getMetadataString(key: String): String? {
                        return metadata?.get(key)?.toString()?.removeSurrounding("\"")
                    }

                    val effectiveDisplayName = dbDisplayName
                        ?: getMetadataString("full_name")
                        ?: getMetadataString("name")
                        ?: getMetadataString("user_name")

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
                    DomainUserProfile(
                        id = row.id,
                        displayName = row.displayName,
                        avatarUrl = row.avatarUrl,
                        email = user?.email,
                        authProvider = provider
                    )
                }
            } else {
                val createdProfile = createProfileFromAuth(userId, user)
                persistOwnUserProfile(createdProfile).getOrThrow()
                createdProfile
            }

            Result.success(profile)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun upsertUserProfile(profile: DomainUserProfile): Result<Unit> =
        withContext(Dispatchers.IO) {
            persistOwnUserProfile(profile)
        }

    suspend fun updateDisplayName(
        userId: String,
        displayName: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (displayName.isBlank()) {
            return@withContext Result.success(Unit)
        }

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

    suspend fun updateAvatarUrl(
        userId: String,
        avatarUrl: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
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

    suspend fun uploadAvatar(
        userId: String,
        imageUri: Uri,
        context: Context
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val timestamp = System.currentTimeMillis()
            val fileName = "${userId}_${timestamp}.jpg"
            val path = fileName

            // Re-encoded like pet photos: fits the bucket's 2 MiB limit and strips EXIF
            // (including GPS location), since avatars are served from a public bucket.
            val imageBytes = runCatching {
                encodePhotoAsJpeg(context, imageUri, MAX_AVATAR_BYTES, AVATAR_MAX_DIMENSION)
            }.getOrElse {
                return@withContext Result.failure(
                    Exception("Could not use this photo. Choose a different image.")
                )
            }

            val bucket = storage.from(BUCKET_NAME)
            bucket.upload(path, imageBytes)

            Result.success(bucket.publicUrl(path))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Deletes one of the user's own uploaded avatars. The object lives at `<file>` inside the
     * `avatars` bucket (the public URL adds `/public/avatars/`), and only files named
     * `<user-id>_...` are touched, so a Google profile photo URL is never acted on.
     */
    suspend fun deleteAvatar(userId: String, avatarUrl: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            try {
                val path = avatarObjectPath(avatarUrl, userId)
                    ?: return@withContext Result.failure(Exception("Not an uploaded avatar"))

                storage.from(BUCKET_NAME).delete(path)
                Result.success(Unit)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    private suspend fun persistOwnUserProfile(
        profile: DomainUserProfile
    ): Result<Unit> {
        return try {
            val parameters = Json.encodeToJsonElement(
                UpsertOwnUserProfileParameters.serializer(),
                UpsertOwnUserProfileParameters(
                    displayName = profile.displayName,
                    avatarUrl = profile.avatarUrl
                )
            ).jsonObject

            postgrest.rpc(
                function = "upsert_own_user_profile",
                parameters = parameters
            )

            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun createProfileFromAuth(
        userId: String,
        user: UserInfo?
    ): DomainUserProfile {
        val provider = getAuthProvider()
        val metadata = user?.userMetadata

        fun getMetadataString(key: String): String? {
            return metadata?.get(key)?.toString()?.removeSurrounding("\"")
        }

        val displayName = when (provider) {
            DomainAuthProvider.GOOGLE -> {
                getMetadataString("full_name")
                    ?: getMetadataString("name")
                    ?: getMetadataString("user_name")
            }
            DomainAuthProvider.EMAIL -> null
        }

        val avatarUrl = when (provider) {
            DomainAuthProvider.GOOGLE -> {
                getMetadataString("avatar_url")
                    ?: getMetadataString("picture")
            }
            DomainAuthProvider.EMAIL -> null
        }

        return DomainUserProfile(
            id = userId,
            displayName = displayName,
            avatarUrl = avatarUrl,
            email = user?.email,
            authProvider = provider
        )
    }
}

/**
 * The object path of one of this user's uploaded avatars, from its public URL, or null when the
 * URL is not an uploaded avatar of [userId] (for example a Google profile photo).
 */
internal fun avatarObjectPath(avatarUrl: String, userId: String): String? {
    val marker = "/public/avatars/"
    if (!avatarUrl.contains(marker)) return null
    val path = avatarUrl.substringAfter(marker).substringBefore('?')
    return path.takeIf { it.startsWith("${userId}_") && !it.contains('/') }
}
