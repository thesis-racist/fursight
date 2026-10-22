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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.thesis.fursight.core.ui.theme.FursightTheme

@Composable
fun SlimPetCareOverviewCard(
    petCount: Int,
    attentionNeeded: Int,
    vaccineStatusToReview: Int,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val successColor = FursightTheme.colors.success

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = colors.surface,
        tonalElevation = 2.dp,
        shadowElevation = 2.dp,
        border = BorderStroke(
            1.dp,
            colors.outlineVariant.copy(alpha = 0.20f)
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp)
        ) {
            Text(
                text = "Pet Care Overview",
                style = MaterialTheme.typography.titleSmall,
                color = colors.onSurface,
                fontWeight = FontWeight.SemiBold
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SlimOverviewStat(
                    modifier = Modifier.weight(1f),
                    title = "Pets",
                    value = petCount.toString(),
                    accentColor = colors.primary
                )

                SlimOverviewStat(
                    modifier = Modifier.weight(1f),
                    title = "Care review",
                    value = attentionNeeded.toString(),
                    accentColor = if (attentionNeeded > 0) colors.tertiary else successColor
                )

                SlimOverviewStat(
                    modifier = Modifier.weight(1f),
                    title = "Vaccine check",
                    value = vaccineStatusToReview.toString(),
                    accentColor = if (vaccineStatusToReview > 0) colors.tertiary else colors.primary
                )
            }
        }
    }
}
