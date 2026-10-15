package com.thesis.fursight.feature.users.domain.model


data class UserProfile(
    val id: String,
    val displayName: String?,
    val avatarUrl: String?,
    val email: String?,
    val authProvider: AuthProvider
) {


    fun getDisplayNameOrDefault(): String =
        displayName?.takeIf { it.isNotBlank() }.orEmpty()


    fun hasAvatar(): Boolean = !avatarUrl.isNullOrBlank()

    companion object {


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