package com.thesis.fursight.feature.auth.presentation.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import com.thesis.fursight.core.ui.theme.rememberAmbientMotionEnabled
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun AnimatedLoginBackground() {
    val motionEnabled = rememberAmbientMotionEnabled()
    val phase: State<Float> = if (motionEnabled) {
        rememberInfiniteTransition(label = "Login aurora").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 18000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "Aurora drift"
        )
    } else {
        rememberUpdatedState(0.18f)
    }

    Box(
        modifier = Modifier.fillMaxSize().drawBehind {
            val drift = sin(phase.value * 2f * PI).toFloat()
            val width = size.width
            val height = size.height
            drawRect(Color(0xFF061324))
            drawRect(
                brush = Brush.verticalGradient(
                    listOf(Color(0xFF0B1B35), Color(0xFF0A2940), Color(0xFF061324))
                )
            )

            // Wide gradients and simple paths replace several moving blur layers.
            val upperGlow = Offset(width * (0.93f - drift * 0.06f), height * 0.15f)
            val lowerGlow = Offset(width * (0.04f + drift * 0.06f), height * 0.83f)
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color(0x8820CABB), Color(0x0020CABB)),
                    center = upperGlow,
                    radius = width * 0.72f
                ),
                radius = width * 0.72f,
                center = upperGlow
            )
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color(0x9927BFC7), Color(0x0027BFC7)),
                    center = lowerGlow,
                    radius = width * 0.82f
                ),
                radius = width * 0.82f,
                center = lowerGlow
            )

            val upperRibbon = Path().apply {
                moveTo(width * -0.16f, height * 0.13f)
                cubicTo(
                    width * 0.34f, height * (0.03f + drift * 0.02f),
                    width * 0.70f, height * 0.16f,
                    width * 1.14f, height * (0.30f - drift * 0.02f)
                )
            }
            val lowerRibbon = Path().apply {
                moveTo(width * -0.13f, height * (0.79f + drift * 0.02f))
                cubicTo(
                    width * 0.20f, height * 0.70f,
                    width * 0.50f, height * 0.93f,
                    width * 1.10f, height * 0.86f
                )
            }
            listOf(upperRibbon, lowerRibbon).forEach { ribbon ->
                drawPath(
                    path = ribbon,
                    brush = Brush.horizontalGradient(
                        listOf(Color(0x0023D7D0), Color(0x5526C6D2), Color(0x003C85E8))
                    ),
                    style = Stroke(width = width * 0.10f, cap = StrokeCap.Round)
                )
                drawPath(
                    path = ribbon,
                    color = Color(0x663FE5E1),
                    style = Stroke(width = width * 0.003f, cap = StrokeCap.Round)
                )
            }

            val points = listOf(
                Offset(0.13f, 0.20f), Offset(0.27f, 0.11f), Offset(0.76f, 0.08f),
                Offset(0.88f, 0.24f), Offset(0.10f, 0.76f), Offset(0.24f, 0.89f),
                Offset(0.63f, 0.86f), Offset(0.84f, 0.93f)
            )
            points.forEachIndexed { index, point ->
                val twinkle = 0.32f + 0.16f *
                    sin(phase.value * 2f * PI + index * 0.8f).toFloat()
                drawCircle(
                    color = Color(0xFF8DECE8).copy(alpha = twinkle),
                    radius = width * 0.003f,
                    center = Offset(width * point.x, height * point.y)
                )
            }
        }
    )
}
