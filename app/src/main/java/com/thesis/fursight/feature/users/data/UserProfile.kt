package com.thesis.fursight.feature.users.data

import kotlinx.serialization.Serializable


@Serializable
data class UserProfile(
    val id: String,
    val displayName: String?,
    val avatarUrl: String?,
    val email: String?,
    val authProvider: AuthProvider
) {


    fun getDisplayNameOrDefault(): String {
        return when (authProvider) {
            AuthProvider.GOOGLE -> displayName ?: email?.substringBefore("@") ?: "User"
            AuthProvider.EMAIL -> displayName ?: "Pet Owner"
        }
    }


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


@Serializable
enum class AuthProvider {

    EMAIL,


    GOOGLE
}
