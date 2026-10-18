package com.thesis.fursight.feature.auth.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Info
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
 * Neutral inline banner for auth confirmations that are not failures.
 *
 * Success and neutral messages used to be published through the same
 * [AuthErrorBanner] channel as real failures. Once every auth screen renders
 * that channel, a successful password-reset request would have been painted
 * with the red warning treatment, implying the request had failed. This banner
 * separates the two visually, by icon, and by live-region politeness, so a
 * neutral message is never mistaken for an error.
 */
@Composable
internal fun AuthNoticeBanner(
    message: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = AUTH_NOTICE_COLOR.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, AUTH_NOTICE_COLOR.copy(alpha = 0.55f)),
        modifier = modifier
            .fillMaxWidth()
            .semantics { liveRegion = LiveRegionMode.Polite }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = Icons.Rounded.Info,
                contentDescription = "Notice",
                tint = AUTH_NOTICE_COLOR
            )
            Text(
                text = message,
                color = Color.White.copy(alpha = 0.96f),
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}