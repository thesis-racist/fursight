package com.thesis.fursight.core.domain

import kotlinx.coroutines.flow.Flow

const val AI_SUGGESTIONS_DEFAULT_ENABLED = true

interface AiSuggestionsProvider {
    val enabled: Flow<Boolean>

    suspend fun setEnabled(enabled: Boolean)
}