package com.thesis.fursight.feature.dashboard.presentation.components

import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue

@Composable
internal fun careHintPulse(isActive: Boolean): Float {
    if (!isActive) return 0f

    val transition = rememberInfiniteTransition(label = "Care hint")
    val pulse by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 4200
                0f at 0
                1f at 680
                0f at 1550
                0f at 4200
            }
        ),
        label = "Unresolved care pulse"
    )
    return pulse
}
