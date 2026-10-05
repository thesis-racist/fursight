package com.thesis.fursight.feature.chatbot.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import com.thesis.fursight.core.domain.AI_SUGGESTIONS_DEFAULT_ENABLED
import com.thesis.fursight.core.domain.AiSuggestionsProvider
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.chatSuggestionPrefsDataStore: DataStore<Preferences> by
    preferencesDataStore(name = "chat_suggestion_prefs")

private object ChatSuggestionKeys {
    val AI_SUGGESTIONS_ENABLED = booleanPreferencesKey("ai_suggestions_enabled")
}

class ChatSuggestionPrefsStore(context: Context) : AiSuggestionsProvider {

    private val dataStore = context.chatSuggestionPrefsDataStore

    override val enabled: Flow<Boolean> =
        dataStore.data.map { preferences ->
            preferences[ChatSuggestionKeys.AI_SUGGESTIONS_ENABLED]
                ?: AI_SUGGESTIONS_DEFAULT_ENABLED
        }

    override suspend fun setEnabled(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[ChatSuggestionKeys.AI_SUGGESTIONS_ENABLED] = enabled
        }
    }
}