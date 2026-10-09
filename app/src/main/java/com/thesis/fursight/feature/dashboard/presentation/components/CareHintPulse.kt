package com.thesis.fursight.feature.dashboard.presentation.components

import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.rememberUpdatedState
import com.thesis.fursight.core.ui.theme.rememberAmbientMotionEnabled

@Composable
internal fun careHintPulse(isActive: Boolean): Float = careHintPulseState(isActive).value

@Composable
internal fun careHintPulseState(isActive: Boolean): State<Float> {
    if (!isActive || !rememberAmbientMotionEnabled()) return rememberUpdatedState(0f)

    val transition = rememberInfiniteTransition(label = "Care hint")
    return transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 3900
                0f at 0
                1f at 520
                0f at 1500
                0f at 3900
            }
        ),
        label = "Unresolved care pulse"
    )
}
