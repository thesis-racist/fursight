package com.thesis.fursight.feature.dashboard.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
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
import com.thesis.fursight.core.model.Species
import com.thesis.fursight.core.ui.logging.quicklog.QuickLogGrid
import com.thesis.fursight.feature.dashboard.presentation.state.ProfileQuickLogType

@Composable
internal fun PetQuickLogSection(
    petSpecies: Species,
    onLogClick: (ProfileQuickLogType) -> Unit
) {
    val colors = MaterialTheme.colorScheme

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = colors.surface,
        tonalElevation = 3.dp,
        shadowElevation = 3.dp,
        border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.22f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Text(
                text = "Quick Logs",
                style = MaterialTheme.typography.titleMedium,
                color = colors.onSurface,
                fontWeight = FontWeight.SemiBold
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "Tap a log type to quickly save today’s update.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(14.dp))

            QuickLogGrid(
                petSpecies = petSpecies,
                onAppetite = {
                    onLogClick(ProfileQuickLogType.Appetite)
                },
                onStool = {
                    onLogClick(ProfileQuickLogType.Stool)
                },
                onEnergy = {
                    onLogClick(ProfileQuickLogType.Energy)
                },
                onWeight = {
                    onLogClick(ProfileQuickLogType.Weight)
                },
                onVaccine = {
                    onLogClick(ProfileQuickLogType.VaccineDeworm)
                }
            )
        }
    }
}