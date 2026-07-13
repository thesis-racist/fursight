package com.thesis.fursight.feature.logs.presentation.components.quicklog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.Vaccines
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.thesis.fursight.R
import com.thesis.fursight.feature.pets.domain.model.Species

@Composable
internal fun QuickLogGrid(
    petSpecies: Species,
    onAppetite: () -> Unit,
    onStool: () -> Unit,
    onEnergy: () -> Unit,
    onWeight: () -> Unit,
    onVaccine: () -> Unit,
    energyIconResForSpecies: (Species) -> Int?
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            QuickLogActionCard(
                modifier = Modifier.weight(1f),
                label = "Appetite",
                subtitle = "Rate meal intake",
                iconRes = R.drawable.ic_appetite_normal,
                onClick = onAppetite
            )
            QuickLogActionCard(
                modifier = Modifier.weight(1f),
                label = "Stool",
                subtitle = "Track stool condition",
                iconRes = R.drawable.ic_stool_normal,
                onClick = onStool
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            QuickLogActionCard(
                modifier = Modifier.weight(1f),
                label = "Energy",
                subtitle = "Mood and behavior",
                iconRes = energyIconResForSpecies(petSpecies),
                onClick = onEnergy
            )
            QuickLogActionCard(
                modifier = Modifier.weight(1f),
                label = "Weight",
                subtitle = "Save current kg",
                icon = Icons.AutoMirrored.Filled.ShowChart,
                onClick = onWeight
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            QuickLogActionCard(
                modifier = Modifier.weight(1f),
                label = "Vaccine",
                subtitle = "Vaccinate or deworm",
                icon = Icons.Default.Vaccines,
                onClick = onVaccine
            )
            Spacer(modifier = Modifier.weight(1f))
        }
    }
}