package com.thesis.fursight.feature.auth.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore("auth_store")

class SessionStore(private val context: Context) {

    private val KEY_SESSION_JSON = stringPreferencesKey("supabase_session_json")
    private val KEY_REMEMBER_ME = booleanPreferencesKey("remember_me")

    /**
     * Flow emitting the stored session JSON.
     * If non-null/non-blank, user is considered logged in (when Remember Me is ON).
     */
    val sessionJson: Flow<String?> = context.dataStore.data.map { prefs ->
        prefs[KEY_SESSION_JSON]
    }

    /**
     * Flow emitting the current Remember Me preference.
     * Defaults to false if not set.
     */
    val rememberMe: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_REMEMBER_ME] ?: false
    }

    suspend fun saveSessionJson(sessionJson: String) {
        context.dataStore.edit { it[KEY_SESSION_JSON] = sessionJson }
    }

    suspend fun clearSession() {
        context.dataStore.edit { it.remove(KEY_SESSION_JSON) }
    }

    /**
     * Saves the Remember Me preference to DataStore.
     * @param value true to persist sessions, false for in-memory only
     */
    suspend fun setRememberMe(value: Boolean) {
        context.dataStore.edit { it[KEY_REMEMBER_ME] = value }
    }
}