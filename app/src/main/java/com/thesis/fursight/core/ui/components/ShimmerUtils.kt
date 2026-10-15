package com.thesis.fursight.core.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.thesis.fursight.core.ui.theme.rememberAmbientMotionEnabled

/**
 * Shared shimmer animation utility for skeleton loading states.
 *
 * Eliminates code duplication across skeleton components by providing
 * a common shimmer effect that respects ambient motion preferences.
 */
@Composable
private fun Modifier.shimmerEffect(
    baseColor: Color,
    highlightColor: Color,
    label: String = "Shimmer effect",
): Modifier {
    if (!rememberAmbientMotionEnabled()) {
        return this.background(baseColor)
    }

    val transition = rememberInfiniteTransition(label = label)
    val shift = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "$label sweep",
    )
    val sweep = shift.value * 900f - 200f
    return this.background(
        Brush.linearGradient(
            colors = listOf(baseColor, highlightColor, baseColor),
            start = Offset(sweep - 220f, 0f),
            end = Offset(sweep, 0f),
        ),
    )
}

/**
 * Shared shimmer modifier for skeleton loading placeholders.
 * Uses standard Material 3 surface colors and respects motion preferences.
 *
 * Usage: add `.skeletonShimmer()` before `.background(...)` in any skeleton component.
 */
@Composable
fun Modifier.skeletonShimmer(): Modifier {
    val colors = androidx.compose.material3.MaterialTheme.colorScheme
    val base = colors.surfaceVariant
    val highlight = colors.surfaceContainerHighest
    return this.shimmerEffect(base, highlight, "Skeleton shimmer")
}