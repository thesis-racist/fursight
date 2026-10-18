package com.thesis.fursight.feature.auth.presentation.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.thesis.fursight.core.ui.theme.rememberAmbientMotionEnabled
import kotlin.math.PI
import kotlin.math.sin

/**
 * Calm theme-aware backdrop for the auth screens: the app background colour with two
 * slowly drifting teal glows. The drift stops when ambient motion is disabled.
 */
@Composable
fun AuthBackground() {
    val motionEnabled = rememberAmbientMotionEnabled()
    val phase: State<Float> = if (motionEnabled) {
        rememberInfiniteTransition(label = "Auth glow").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 20000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "Auth glow drift"
        )
    } else {
        rememberUpdatedState(0.18f)
    }
    val dark = authIsDark()
    val base = MaterialTheme.colorScheme.background
    val glow = if (dark) Color(0xFF1AA89A) else Color(0xFF7ADBCB)
    val glowAlpha = if (dark) 0.30f else 0.34f

    Box(
        modifier = Modifier.fillMaxSize().drawBehind {
            val drift = sin(phase.value * 2f * PI).toFloat()
            drawRect(base)
            val upper = Offset(size.width * (0.92f - drift * 0.05f), size.height * 0.04f)
            val lower = Offset(size.width * (0.02f + drift * 0.05f), size.height * 0.98f)
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(glow.copy(alpha = glowAlpha), glow.copy(alpha = 0f)),
                    center = upper,
                    radius = size.width * 0.95f
                ),
                radius = size.width * 0.95f,
                center = upper
            )
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(glow.copy(alpha = glowAlpha * 0.8f), glow.copy(alpha = 0f)),
                    center = lower,
                    radius = size.width * 0.85f
                ),
                radius = size.width * 0.85f,
                center = lower
            )
        }
    )
}
