package com.thesis.fursight.feature.users.data

import kotlinx.serialization.Serializable

/**
 * Data class representing a user's profile information.
 *
 * This class holds both locally cached and Supabase-sourced profile data
 * including the display name, avatar URL, email, and authentication provider.
 *
 * @property id The unique user ID (UUID from Supabase Auth)
 * @property displayName The user's display name (nullable, defaults to "Pet Owner" for email users)
 * @property avatarUrl URL to the user's avatar image (nullable, stored in Supabase Storage)
 * @property email The user's email address from Supabase Auth
 * @property authProvider The authentication method used (EMAIL or GOOGLE)
 */
@Serializable
data class UserProfile(
    val id: String,
    val displayName: String?,
    val avatarUrl: String?,
    val email: String?,
    val authProvider: AuthProvider
) {
    /**
     * Returns the display name to show in the UI.
     * Falls back to "Pet Owner" for email users with no custom name.
     */
    fun getDisplayNameOrDefault(): String {
        return when (authProvider) {
            AuthProvider.GOOGLE -> displayName ?: email?.substringBefore("@") ?: "User"
            AuthProvider.EMAIL -> displayName ?: "Pet Owner"
        }
    }

    /**
     * Returns true if the user has a custom avatar set.
     * For Google users, this could be the Google profile photo.
     * For email users, this is a custom uploaded image.
     */
    fun hasAvatar(): Boolean = !avatarUrl.isNullOrBlank()

    companion object {
        /**
         * Creates a default UserProfile for email users.
         */
        fun defaultEmailUser(id: String, email: String?): UserProfile {
            return UserProfile(
                id = id,
                displayName = null,
                avatarUrl = null,
                email = email,
                authProvider = AuthProvider.EMAIL
            )
        }
    }
}

/**
 * Enum representing the authentication provider used by the user.
 */
@Serializable
enum class AuthProvider {
    /** User signed up with email and password */
    EMAIL,

    /** User signed in with Google */
    GOOGLE
}
