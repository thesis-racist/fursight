package com.thesis.fursight.feature.users.presentation.components

import androidx.compose.runtime.Composable

@Composable
internal fun ProfilePreferencesSection(
    notificationsEnabled: Boolean,
    remindersEnabled: Boolean,
    aiSuggestionsEnabled: Boolean,
    onNotificationsChange: (Boolean) -> Unit,
    onRemindersChange: (Boolean) -> Unit,
    onAiSuggestionsChange: (Boolean) -> Unit
) {
    ProfileSectionCard(
        title = "Preferences",
        subtitle = "Control how the app behaves"
    ) {
        PreferenceToggleRow(
            title = "Notifications",
            subtitle = "Receive reminders and updates",
            checked = notificationsEnabled,
            onCheckedChange = onNotificationsChange
        )

        PreferenceDivider()

        PreferenceToggleRow(
            title = "Reminder Alerts",
            subtitle = "Show pet-care and vaccine reminders",
            checked = remindersEnabled,
            onCheckedChange = onRemindersChange
        )

        PreferenceDivider()

        PreferenceToggleRow(
            title = "AI Quick Suggestions",
            subtitle = "Show suggested prompts in AI chat",
            checked = aiSuggestionsEnabled,
            onCheckedChange = onAiSuggestionsChange
        )
    }
}
