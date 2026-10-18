package com.thesis.fursight.feature.auth.presentation.components

import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.material3.MaterialTheme

/**
 * The opt-in "Remember me" control on the login form.
 *
 * State is hoisted in `LoginScreen` so the choice survives navigation and decides
 * session persistence for every sign-in path. It starts unchecked: writing an
 * encrypted session file must be something the user asks for. The register form
 * deliberately shows no checkbox of its own.
 */
@Composable
internal fun RememberMeCheckbox(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Checkbox(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = CheckboxDefaults.colors(
                checkedColor = MaterialTheme.colorScheme.primary,
                uncheckedColor = MaterialTheme.colorScheme.onSurfaceVariant,
                checkmarkColor = MaterialTheme.colorScheme.onPrimary
            )
        )
        Text("Remember me", color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}