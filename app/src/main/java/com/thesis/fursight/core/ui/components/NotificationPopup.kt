package com.thesis.fursight.core.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.shape.RoundedCornerShape

@Composable
private fun NotificationPopup(
    expanded: Boolean,
    attentionCount: Int,
    vaccinesDue: Int,
    onDismiss: () -> Unit
) {
    val colors = MaterialTheme.colorScheme

    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(18.dp),
        containerColor = colors.surface,
        shadowElevation = 12.dp,
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .width(320.dp)
                .padding(14.dp)
        ) {
            Text(
                text = "Notifications",
                color = colors.onSurface,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "Reminders and updates for your pets.",
                color = colors.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall
            )

            Spacer(modifier = Modifier.height(12.dp))

            if (attentionCount == 0) {
                Text(
                    text = "No new notifications",
                    color = colors.onSurface,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "You’re all caught up for now.",
                    color = colors.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall
                )
            } else {
                NotificationPopupItem(
                    title = "Care attention needed",
                    message = "$attentionCount pet(s) currently need attention.",
                    statusText = "Pending",
                    statusColor = colors.tertiary,
                    statusBackground = colors.tertiary.copy(alpha = 0.14f)
                )

                Spacer(modifier = Modifier.height(10.dp))

                NotificationPopupItem(
                    title = "Vaccination reminder",
                    message = "$vaccinesDue pet(s) may need a vaccine update.",
                    statusText = "Pending",
                    statusColor = colors.tertiary,
                    statusBackground = colors.tertiary.copy(alpha = 0.14f)
                )
            }
        }
    }
}