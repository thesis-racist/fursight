package com.thesis.fursight.feature.users.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import com.thesis.fursight.feature.users.domain.model.AuthProvider as DomainAuthProvider
import com.thesis.fursight.feature.users.data.AuthProvider as StoredAuthProvider
import com.thesis.fursight.feature.users.data.UserProfile as StoredUserProfile
import com.thesis.fursight.feature.users.domain.model.UserProfile as DomainUserProfile

private val Context.userProfileDataStore: DataStore<Preferences> by
    preferencesDataStore(name = "user_profile")

private object UserProfileKeys {
    val PROFILE_JSON = stringPreferencesKey("user_profile_json")
}

class UserProfileStore(
    private val context: Context
) {

    val userProfileFlow: Flow<DomainUserProfile?> =
        context.userProfileDataStore.data.map { preferences ->
            preferences[UserProfileKeys.PROFILE_JSON]
                ?.let(::deserializeProfile)
                ?.toDomain()
        }

    suspend fun saveUserProfile(profile: DomainUserProfile) {
        context.userProfileDataStore.edit { preferences ->
            preferences[UserProfileKeys.PROFILE_JSON] =
                Json.encodeToString(profile.toStored())
        }
    }

    suspend fun clearUserProfile() {
        context.userProfileDataStore.edit { preferences ->
            preferences.remove(UserProfileKeys.PROFILE_JSON)
        }
    }

    private fun deserializeProfile(json: String): StoredUserProfile? {
        return runCatching {
            Json.decodeFromString<StoredUserProfile>(json)
        }.getOrNull()
    }
}

private fun StoredUserProfile.toDomain(): DomainUserProfile {
    return DomainUserProfile(
        id = id,
        displayName = displayName,
        avatarUrl = avatarUrl,
        email = email,
        authProvider = when (authProvider) {
            StoredAuthProvider.EMAIL -> DomainAuthProvider.EMAIL
            StoredAuthProvider.GOOGLE -> DomainAuthProvider.GOOGLE
        }
    )
}

private fun DomainUserProfile.toStored(): StoredUserProfile {
    return StoredUserProfile(
        id = id,
        displayName = displayName,
        avatarUrl = avatarUrl,
        email = email,
        authProvider = when (authProvider) {
            DomainAuthProvider.EMAIL -> StoredAuthProvider.EMAIL
            DomainAuthProvider.GOOGLE -> StoredAuthProvider.GOOGLE
        }
    )
}