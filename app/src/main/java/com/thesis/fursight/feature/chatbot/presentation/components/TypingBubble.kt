package com.thesis.fursight.feature.chatbot.presentation.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.thesis.fursight.core.ui.theme.rememberAmbientMotionEnabled
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.sin

@Composable
fun TypingBubble() {
    val colors = MaterialTheme.colorScheme
    val motionEnabled = rememberAmbientMotionEnabled()
    val liftPx = with(LocalDensity.current) { 6.dp.toPx() }
    val phase: State<Float> = if (motionEnabled) {
        rememberInfiniteTransition(label = "FurSight typing").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(1050, easing = LinearEasing)),
            label = "Three-dot wave"
        )
    } else {
        rememberUpdatedState(0f)
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Start
    ) {
        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = colors.primary.copy(alpha = 0.10f),
                border = BorderStroke(1.dp, colors.primary.copy(alpha = 0.08f))
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier
                        .size(34.dp)
                        .padding(7.dp)
                )
            }

            Surface(
                modifier = Modifier.semantics {
                    contentDescription = "Waiting for FurSight AI to reply"
                },
                shape = RoundedCornerShape(
                    topStart = 22.dp,
                    topEnd = 22.dp,
                    bottomStart = 8.dp,
                    bottomEnd = 22.dp
                ),
                color = colors.surface.copy(alpha = 0.96f),
                border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.45f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 17.dp, vertical = 17.dp),
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(3) { index ->
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .graphicsLayer {
                                    val wave = max(
                                        0f,
                                        sin(phase.value * 2f * PI - index * 0.8f).toFloat()
                                    )
                                    translationY = if (motionEnabled) -liftPx * wave else 0f
                                    alpha = 0.55f + 0.45f * wave
                                }
                                .background(colors.primary, CircleShape)
                        )
                    }
                }
            }
        }
    }
}
