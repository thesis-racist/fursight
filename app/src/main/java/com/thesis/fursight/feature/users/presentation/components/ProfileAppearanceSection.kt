package com.thesis.fursight.feature.users.presentation.components

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.thesis.fursight.core.ui.theme.ThemePreference

@Composable
internal fun ProfileAppearanceSection(
    currentTheme: ThemePreference,
    onThemeChange: (ThemePreference) -> Unit
) {
    ProfileSectionCard(
        title = "Appearance",
        subtitle = "Choose how the app looks"
    ) {
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier.fillMaxWidth()
        ) {
            SegmentedButton(
                selected = currentTheme == ThemePreference.LIGHT,
                onClick = {
                    onThemeChange(ThemePreference.LIGHT)
                },
                shape = SegmentedButtonDefaults.itemShape(0, 3)
            ) {
                Text("Light")
            }

            SegmentedButton(
                selected = currentTheme == ThemePreference.DARK,
                onClick = {
                    onThemeChange(ThemePreference.DARK)
                },
                shape = SegmentedButtonDefaults.itemShape(1, 3)
            ) {
                Text("Dark")
            }

            SegmentedButton(
                selected = currentTheme == ThemePreference.SYSTEM,
                onClick = {
                    onThemeChange(ThemePreference.SYSTEM)
                },
                shape = SegmentedButtonDefaults.itemShape(2, 3)
            ) {
                Text("System")
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = when (currentTheme) {
                ThemePreference.LIGHT -> "Light mode is currently active."
                ThemePreference.DARK -> "Dark mode is currently active."
                ThemePreference.SYSTEM -> "The app follows your device appearance."
            },
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall
        )
    }
}
