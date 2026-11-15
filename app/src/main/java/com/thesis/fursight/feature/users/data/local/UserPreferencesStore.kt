package com.thesis.fursight.feature.users.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import com.thesis.fursight.feature.users.domain.model.UserPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.userPreferencesDataStore: DataStore<Preferences> by
    preferencesDataStore(name = "user_preferences")

private object UserPreferencesKeys {
    val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
    val REMINDERS_ENABLED = booleanPreferencesKey("reminders_enabled")
    val AI_SUGGESTIONS_ENABLED = booleanPreferencesKey("ai_suggestions_enabled")
    val PERMISSION_SETUP_DONE = booleanPreferencesKey("permission_setup_done")
}

class UserPreferencesStore(
    private val context: Context
) {
    val preferences: Flow<UserPreferences> =
        context.userPreferencesDataStore.data.map { prefs ->
            UserPreferences(
                notificationsEnabled = prefs[UserPreferencesKeys.NOTIFICATIONS_ENABLED]
                    ?: true,
                remindersEnabled = prefs[UserPreferencesKeys.REMINDERS_ENABLED]
                    ?: true,
                aiSuggestionsEnabled =
                prefs[UserPreferencesKeys.AI_SUGGESTIONS_ENABLED] ?: true
            )
        }

    suspend fun save(preferences: UserPreferences) {
        context.userPreferencesDataStore.edit { prefs ->
            prefs[UserPreferencesKeys.NOTIFICATIONS_ENABLED] =
                preferences.notificationsEnabled
            prefs[UserPreferencesKeys.REMINDERS_ENABLED] =
                preferences.remindersEnabled
            prefs[UserPreferencesKeys.AI_SUGGESTIONS_ENABLED] =
                preferences.aiSuggestionsEnabled
        }
    }

    /**
     * Whether this phone already saw the one-time "Set up FurSight" permission sheet. Kept per
     * device (not per account) because the permissions themselves belong to the phone.
     */
    val permissionSetupDone: Flow<Boolean> =
        context.userPreferencesDataStore.data.map { prefs ->
            prefs[UserPreferencesKeys.PERMISSION_SETUP_DONE] ?: false
        }

    suspend fun markPermissionSetupDone() {
        context.userPreferencesDataStore.edit { prefs ->
            prefs[UserPreferencesKeys.PERMISSION_SETUP_DONE] = true
        }
    }
}
