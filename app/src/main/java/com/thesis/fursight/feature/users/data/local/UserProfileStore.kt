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

/**
 * DataStore name for user profile preferences.
 */
private val Context.userProfileDataStore: DataStore<Preferences> by preferencesDataStore(name = "user_profile")

/**
 * Keys for user profile preferences.
 */
private object UserProfileKeys {
    val PROFILE_JSON = stringPreferencesKey("user_profile_json")
}

/**
 * Local data store for caching user profile information.
 *
 * This class provides local persistence of user profile data using DataStore,
 * allowing quick access to profile information without network calls.
 * The cached data is used as a fallback when offline and for immediate UI updates.
 *
 * @param context The application context for accessing DataStore
 */
class UserProfileStore(private val context: Context) {

    /**
     * Flow of the cached user profile, emits null if no profile is cached.
     */
    val userProfileFlow: Flow<UserProfile?> = context.userProfileDataStore.data
        .map { preferences ->
            val json = preferences[UserProfileKeys.PROFILE_JSON]
            json?.let { deserializeProfile(it) }
        }

    /**
     * Saves the user profile to local DataStore cache.
     *
     * @param profile The user profile to cache
     */
    suspend fun saveUserProfile(profile: UserProfile) {
        context.userProfileDataStore.edit { preferences ->
            preferences[UserProfileKeys.PROFILE_JSON] = serializeProfile(profile)
        }
    }

    /**
     * Clears the cached user profile.
     * Call this when the user signs out.
     */
    suspend fun clearUserProfile() {
        context.userProfileDataStore.edit { preferences ->
            preferences.remove(UserProfileKeys.PROFILE_JSON)
        }
    }

    /**
     * Serializes a UserProfile to JSON string.
     *
     * @param profile The profile to serialize
     * @return JSON string representation
     */
    private fun serializeProfile(profile: UserProfile): String {
        return Json.encodeToString(profile)
    }

    /**
     * Deserializes a JSON string to UserProfile.
     *
     * @param json The JSON string to deserialize
     * @return The deserialized UserProfile, or null if parsing fails
     */
    private fun deserializeProfile(json: String): UserProfile? {
        return try {
            Json.decodeFromString<UserProfile>(json)
        } catch (e: Exception) {
            null
        }
    }
}
