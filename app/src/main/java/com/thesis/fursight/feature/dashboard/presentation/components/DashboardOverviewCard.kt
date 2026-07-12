package com.thesis.fursight.feature.dashboard.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun DashboardOverviewCard(
    petCount: Int,
    attentionNeeded: Int,
    dueVaccines: Int
) {
    val colors = MaterialTheme.colorScheme
    val success = Color(0xFF22C55E)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = colors.surface,
        tonalElevation = 4.dp,
        shadowElevation = 4.dp,
        border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.22f))
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(
                text = "Pet Care Overview",
                style = MaterialTheme.typography.titleMedium,
                color = colors.onSurface,
                fontWeight = FontWeight.SemiBold
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CompactStatCard(
                    modifier = Modifier.weight(1f),
                    label = "Pets",
                    value = petCount.toString(),
                    valueColor = colors.onSurface,
                    containerColor = colors.surfaceVariant.copy(alpha = 0.72f)
                )

                CompactStatCard(
                    modifier = Modifier.weight(1f),
                    label = "Attention",
                    value = attentionNeeded.toString(),
                    valueColor = if (attentionNeeded > 0) colors.tertiary else success,
                    containerColor = if (attentionNeeded > 0) {
                        colors.tertiary.copy(alpha = 0.12f)
                    } else {
                        success.copy(alpha = 0.12f)
                    }
                )

                CompactStatCard(
                    modifier = Modifier.weight(1f),
                    label = "Vaccines",
                    value = dueVaccines.toString(),
                    valueColor = if (dueVaccines > 0) colors.tertiary else colors.primary,
                    containerColor = if (dueVaccines > 0) {
                        colors.tertiary.copy(alpha = 0.12f)
                    } else {
                        colors.primary.copy(alpha = 0.12f)
                    }
                )
            }
        }
    }
}