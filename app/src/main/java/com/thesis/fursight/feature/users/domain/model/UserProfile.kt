package com.thesis.fursight.feature.users.domain.model

import com.thesis.fursight.feature.auth.domain.model.AuthProvider

/**
 * Domain model representing a user's profile information.
 * Pure Kotlin — no Android or serialization dependencies.
 *
 * @property id The unique user ID (UUID from Supabase Auth)
 * @property displayName The user's display name (nullable)
 * @property avatarUrl URL to the user's avatar image (nullable)
 * @property email The user's email address
 * @property authProvider The authentication method used (EMAIL or GOOGLE)
 */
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