package com.thesis.fursight.feature.users.domain.model

data class UserPreferences(
    val notificationsEnabled: Boolean = true,
    val remindersEnabled: Boolean = true,
    val aiSuggestionsEnabled: Boolean = true
)