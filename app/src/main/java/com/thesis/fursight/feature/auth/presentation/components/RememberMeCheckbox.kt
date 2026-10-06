package com.thesis.fursight.feature.auth.presentation.components

import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color

/**
 * The opt-in "Remember me" control shared by the login and register forms.
 *
 * State is hoisted so a single choice carries across both screens and decides
 * session persistence for every sign-in path. It starts unchecked: writing an
 * encrypted session file must be something the user asks for.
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
                checkedColor = Color(0xFF14B8A6),
                uncheckedColor = Color.White.copy(alpha = 0.70f),
                checkmarkColor = Color.Black
            )
        )
        Text("Remember me", color = Color.White.copy(alpha = 0.90f))
    }
}