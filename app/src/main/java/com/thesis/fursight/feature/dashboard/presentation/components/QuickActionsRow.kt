package com.thesis.fursight.feature.dashboard.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.NoteAdd
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun QuickActionsRow(
    onLogUpdate: () -> Unit,
    onOpenAi: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        PremiumQuickActionCard(
            modifier = Modifier.weight(1f),
            icon = Icons.Default.NoteAdd,
            label = "Log update",
            subtitle = "Record a symptom or note",
            onClick = onLogUpdate
        )

        PremiumQuickActionCard(
            modifier = Modifier.weight(1f),
            icon = Icons.Default.AutoAwesome,
            label = "FurSight AI",
            subtitle = "Ask about pet care",
            onClick = onOpenAi
        )
    }
}
