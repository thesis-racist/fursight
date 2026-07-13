package com.thesis.fursight.feature.dashboard.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun QuickActionsRow(
    onRecords: () -> Unit,
    onFindVet: () -> Unit,
    onAiCare: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        PremiumQuickActionCard(
            modifier = Modifier.weight(1f),
            icon = Icons.Default.Description,
            label = "Records",
            subtitle = "View logs",
            onClick = onRecords
        )

        PremiumQuickActionCard(
            modifier = Modifier.weight(1f),
            icon = Icons.Default.LocationOn,
            label = "Find Vet",
            subtitle = "Nearby clinics",
            onClick = onFindVet
        )
    }
}