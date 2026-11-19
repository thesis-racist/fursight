package com.thesis.fursight.feature.dashboard.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.thesis.fursight.core.ui.theme.rememberAmbientMotionEnabled
import com.thesis.fursight.feature.dashboard.presentation.state.FuriAssessmentState
import com.thesis.fursight.feature.dashboard.presentation.state.PetCareCardState

@Composable
internal fun FuriAssessmentAction(
    petName: String,
    state: FuriAssessmentState?,
    onAssess: () -> Unit,
    modifier: Modifier = Modifier
) {
    val actionLabel = when (state) {
        FuriAssessmentState.Loading -> {
            FuriAssessmentLoading(petName, modifier)
            return
        }
        is FuriAssessmentState.Ready -> "Refresh Furi assessment"
        is FuriAssessmentState.Failed -> "Try Furi again"
        null -> "Get Furi assessment"
    }
    var confirm by remember(petName) { mutableStateOf(false) }
    Column(modifier = modifier.fillMaxWidth()) {
        if (state is FuriAssessmentState.Failed) {
            Text(state.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        }
        TextButton(
            onClick = { confirm = true },
            modifier = Modifier.testTag("furi_assessment_action")
        ) {
            Text(actionLabel)
        }
    }
    if (confirm) {
        AlertDialog(
            onDismissRequest = { confirm = false },
            title = { Text("Ask Furi about $petName?") },
            text = {
                Text(
                    "Furi uses this pet’s profile, recent check-ins, Care Passport history, and conditions " +
                        "you’ve chosen to share with AI to suggest a next step."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirm = false
                    onAssess()
                }) { Text("Ask Furi") }
            },
            dismissButton = {
                TextButton(onClick = { confirm = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
internal fun FuriAssessmentLoading(petName: String, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(shape = CircleShape, color = colors.primaryContainer) {
                    Icon(
                        Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = colors.onPrimaryContainer,
                        modifier = Modifier.padding(9.dp).size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite }) {
                    Text("Furi is reviewing $petName’s care", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "Checking recent logs and care records.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                }
            }
            if (rememberAmbientMotionEnabled()) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth().height(3.dp).clip(CircleShape),
                    color = colors.primary,
                    trackColor = colors.primaryContainer
                )
            }
        }
    }
}

@Composable
internal fun FuriHomeRecommendation(
    card: PetCareCardState,
    onOpenProfile: () -> Unit,
    modifier: Modifier = Modifier
) {
    val nextStep = card.furiNextStep ?: return
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onOpenProfile,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, petStateAccent(card).copy(alpha = 0.65f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        if (card.isUrgent) "Care alert" else "Furi’s recommendation",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text("${card.pet.name} · ${card.displayStatus}", style = MaterialTheme.typography.labelMedium)
                }
                Box(modifier = Modifier.size(36.dp), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Pets, contentDescription = null, tint = colors.onSurfaceVariant)
                    if (!card.pet.imageUri.isNullOrBlank()) {
                        AsyncImage(
                            model = card.pet.imageUri,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.matchParentSize().clip(CircleShape)
                        )
                    }
                }
            }
            Text(nextStep, style = MaterialTheme.typography.bodyMedium)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text("View on profile", style = MaterialTheme.typography.labelLarge, color = colors.primary)
                Icon(
                    Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}
