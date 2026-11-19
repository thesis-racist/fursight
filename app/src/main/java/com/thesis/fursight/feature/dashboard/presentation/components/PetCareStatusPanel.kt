package com.thesis.fursight.feature.dashboard.presentation.components

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.PriorityHigh
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.thesis.fursight.feature.dashboard.presentation.state.CarePriority
import com.thesis.fursight.feature.dashboard.presentation.state.PetCareCardState
import com.thesis.fursight.feature.dashboard.presentation.state.PetHealthState
import com.thesis.fursight.core.util.PetWeightAssessment
import com.thesis.fursight.core.util.PetWeightStatus

@Composable
internal fun PetCareStatusPanel(
    card: PetCareCardState,
    onAction: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val accent by animateColorAsState(
        targetValue = petStateAccent(card),
        animationSpec = tween(360),
        label = "Care status color"
    )
    val pulse = careHintPulse(card.isAttentionCue)
    val actionLabel = when {
        card.sourceLogId != null -> "Review & update"
        card.weightAssessment?.status == PetWeightStatus.ABOVE_EXPECTED_RANGE ||
            card.weightAssessment?.status == PetWeightStatus.BELOW_EXPECTED_RANGE -> "Update weight"
        card.hasScheduledDueCare -> "Log care"
        card.priority == CarePriority.FOLLOW_UP -> "Update care"
        card.priority == CarePriority.CHECK_IN -> "Log care"
        else -> null
    }
    val icon = when (card.healthState) {
        PetHealthState.URGENT -> Icons.Rounded.PriorityHigh
        PetHealthState.OBSERVE, PetHealthState.CONCERN, PetHealthState.DRIFTING,
        PetHealthState.RECOVERING -> Icons.Rounded.Visibility
        PetHealthState.THRIVING, PetHealthState.STEADY -> Icons.Rounded.Check
        else -> Icons.Rounded.Event
    }

    Surface(
        onClick = onAction,
        enabled = actionLabel != null,
        modifier = modifier.fillMaxWidth().graphicsLayer {
            scaleX = 1f + pulse * 0.005f
            scaleY = 1f + pulse * 0.005f
        },
        shape = RoundedCornerShape(26.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.22f + pulse * 0.37f)),
        shadowElevation = 7.dp
    ) {
        Row(
            modifier = Modifier.animateContentSize(tween(260)).padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier.size(56.dp).graphicsLayer {
                    scaleX = 1f + pulse * 0.12f
                    scaleY = 1f + pulse * 0.12f
                }.background(accent.copy(alpha = 0.11f + pulse * 0.14f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier.size(39.dp).background(accent, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.size(23.dp))
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    card.displayStatus,
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.onSurface,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                val observation = card.furiObservation ?: card.detail
                if (observation.isNotBlank()) {
                    Text(observation, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                }
                card.weightAssessment
                    ?.takeUnless { it.status == PetWeightStatus.NO_REFERENCE }
                    ?.let { assessment ->
                        Text(
                            weightAssessmentLabel(assessment),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (assessment.status == PetWeightStatus.ABOVE_EXPECTED_RANGE ||
                                assessment.status == PetWeightStatus.BELOW_EXPECTED_RANGE) {
                                accent
                            } else {
                                colors.onSurfaceVariant
                            },
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                card.furiNextStep?.let { nextStep ->
                    if (!card.isUrgent) {
                        Text("Furi suggests", style = MaterialTheme.typography.labelMedium,
                            color = colors.primary, modifier = Modifier.padding(top = 6.dp))
                    }
                    Text(
                        nextStep,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurface,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
                if (actionLabel != null) {
                    Surface(
                        modifier = Modifier.padding(top = 8.dp),
                        shape = CircleShape,
                        color = accent
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                actionLabel,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = colors.surface,
                                maxLines = 1
                            )
                            Icon(
                                Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                tint = colors.surface,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun weightAssessmentLabel(assessment: PetWeightAssessment): String =
    when (assessment.status) {
        PetWeightStatus.BELOW_EXPECTED_RANGE -> "Weight is low"
        PetWeightStatus.WITHIN_EXPECTED_RANGE -> "Weight looks good"
        PetWeightStatus.ABOVE_EXPECTED_RANGE -> "Weight is high"
        PetWeightStatus.GROWING -> "Still growing"
        PetWeightStatus.NO_REFERENCE -> ""
    }
