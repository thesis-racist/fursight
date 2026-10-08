package com.thesis.fursight.core.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.thesis.fursight.core.common.notifications.NotificationPromptState

@Composable
fun NotificationPermissionBanner(
    state: NotificationPromptState,
    onRequestPermission: () -> Unit,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (state == NotificationPromptState.Hidden) return
    val colors = MaterialTheme.colorScheme
    ElevatedCard(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = colors.surfaceContainerHigh)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "Get care reminders",
                style = MaterialTheme.typography.titleSmall,
                color = colors.onSurface
            )
            Text(
                text = if (state == NotificationPromptState.PermanentlyDenied) {
                    "Notifications are turned off. Open settings to get due-today and overdue care reminders."
                } else {
                    "Allow notifications to get due-today and overdue care reminders."
                },
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onDismiss) {
                    Text(text = "Not now")
                }
                if (state == NotificationPromptState.PermanentlyDenied) {
                    TextButton(onClick = onOpenSettings) {
                        Text(text = "Open settings")
                    }
                } else {
                    TextButton(
                        onClick = onRequestPermission,
                        colors = ButtonDefaults.textButtonColors(contentColor = colors.primary)
                    ) {
                        Text(text = "Allow")
                    }
                }
            }
        }
    }
}