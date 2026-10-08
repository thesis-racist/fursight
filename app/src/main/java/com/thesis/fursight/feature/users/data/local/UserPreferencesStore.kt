package com.thesis.fursight.feature.users.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import com.thesis.fursight.core.domain.AiSuggestionsProvider
import com.thesis.fursight.core.domain.NotificationDeliveryPreferenceProvider
import com.thesis.fursight.feature.users.domain.model.UserPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.userPreferencesDataStore: DataStore<Preferences> by
    preferencesDataStore(name = "user_preferences")

private object UserPreferencesKeys {
    val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
    val REMINDERS_ENABLED = booleanPreferencesKey("reminders_enabled")
    val AI_SUGGESTIONS_ENABLED = booleanPreferencesKey("ai_suggestions_enabled")
}

class UserPreferencesStore(
    private val context: Context
) : AiSuggestionsProvider, NotificationDeliveryPreferenceProvider {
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

    override val enabled: Flow<Boolean> =
        preferences.map { it.aiSuggestionsEnabled }

    override suspend fun areNotificationsEnabled(): Boolean =
        preferences.first().notificationsEnabled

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

    override suspend fun setEnabled(enabled: Boolean) {
        context.userPreferencesDataStore.edit { prefs ->
            prefs[UserPreferencesKeys.AI_SUGGESTIONS_ENABLED] = enabled
        }
    }
}
