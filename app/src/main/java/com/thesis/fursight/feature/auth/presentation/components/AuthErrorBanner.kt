package com.thesis.fursight.feature.auth.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/**
 * Persistent inline error banner for the auth screens.
 *
 * Auth failures used to be reported only through a transient `Toast`, which
 * auto-dismissed after roughly two seconds, sat at the very bottom of the
 * screen, and was never announced by TalkBack. That made a rejected sign-in
 * look like the app had done nothing at all. The banner stays on screen until
 * the user navigates away or starts another attempt, and declares an assertive
 * live region so screen readers announce it as soon as it appears.
 */
@Composable
internal fun AuthErrorBanner(
    message: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = AUTH_ERROR_COLOR.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, AUTH_ERROR_COLOR.copy(alpha = 0.55f)),
        modifier = modifier
            .fillMaxWidth()
            .semantics { liveRegion = LiveRegionMode.Assertive }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = Icons.Filled.Warning,
                contentDescription = "Error",
                tint = AUTH_ERROR_COLOR
            )
            Column {
                Text(
                    text = message,
                    color = Color.White.copy(alpha = 0.96f),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }
}
