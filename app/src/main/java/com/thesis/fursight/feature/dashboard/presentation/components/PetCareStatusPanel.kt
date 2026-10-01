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
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.PriorityHigh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.thesis.fursight.feature.dashboard.presentation.state.CarePriority
import com.thesis.fursight.feature.dashboard.presentation.state.PetCareCardState

@Composable
internal fun PetCareStatusPanel(
    card: PetCareCardState,
    onAction: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val accent by animateColorAsState(
        targetValue = careAccent(card.priority),
        animationSpec = tween(360),
        label = "Care status color"
    )
    val pulse = careHintPulse(card.priority != CarePriority.ON_TRACK)
    val actionLabel = when {
        card.sourceLogId != null -> "Review & update"
        card.hasScheduledDueCare -> "Log care"
        card.priority == CarePriority.FOLLOW_UP -> "Update care"
        card.priority == CarePriority.CHECK_IN -> "Check in"
        else -> null
    }
    val icon = when (card.priority) {
        CarePriority.ATTENTION -> Icons.Default.PriorityHigh
        CarePriority.FOLLOW_UP -> Icons.Default.Event
        CarePriority.CHECK_IN -> Icons.Default.Event
        CarePriority.ON_TRACK -> Icons.Default.Check
    }

    Surface(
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
                    Icon(icon, contentDescription = null, tint = Color.White,
                        modifier = Modifier.size(23.dp))
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    card.priority.sectionTitle,
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.onSurface,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    card.detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (actionLabel != null) {
                TextButton(onClick = onAction) {
                    Text(actionLabel, maxLines = 1)
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null,
                        modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}
