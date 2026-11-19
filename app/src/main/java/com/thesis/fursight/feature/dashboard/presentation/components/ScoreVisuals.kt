package com.thesis.fursight.feature.dashboard.presentation.components


import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import com.thesis.fursight.core.ui.theme.FursightTheme
import com.thesis.fursight.core.ui.theme.rememberAmbientMotionEnabled
import androidx.compose.ui.graphics.lerp
import com.thesis.fursight.feature.dashboard.presentation.state.CareBand
import com.thesis.fursight.feature.dashboard.presentation.state.PetHealthState
import com.thesis.fursight.feature.dashboard.presentation.state.PetTone
import com.thesis.fursight.feature.dashboard.presentation.state.PetMood
import com.thesis.fursight.feature.dashboard.presentation.state.PetMoodState
import com.thesis.fursight.feature.dashboard.presentation.state.ringFill
import com.thesis.fursight.feature.dashboard.presentation.state.WellnessBand

/** One color per wellness band, shared by every score surface so a band always looks the same. */
@Composable
@ReadOnlyComposable
internal fun wellnessBandColor(band: WellnessBand?): Color {
    val status = FursightTheme.colors
    return when (band) {
        WellnessBand.THRIVING -> status.success
        WellnessBand.FAIR -> MaterialTheme.colorScheme.primary
        WellnessBand.OBSERVE -> status.warning
        WellnessBand.NEEDS_ATTENTION -> status.attention
        null -> status.neutral
    }
}

/**
 * The pet's live health colour. The tone (0-100) slides smoothly along green, lime, yellow,
 * amber, orange and red (interpolated in Oklab by Compose's [lerp]), so a pet slowly turning
 * from green to lime is visible. Low confidence (silent days) fades the colour toward grey:
 * grey means "unknown", never "fine".
 */
@Composable
@ReadOnlyComposable
internal fun toneColor(tone: Int?, confidence: Float = 1f): Color {
    val status = FursightTheme.colors
    val dark = status.isDark
    val stops = listOf(
        100 to status.success,
        80 to healthLime(dark),
        62 to healthYellow(dark),
        45 to status.warning,
        25 to healthOrange(dark),
        10 to status.attention
    )
    val value = tone ?: return status.neutral
    val color = when {
        value >= stops.first().first -> stops.first().second
        value <= stops.last().first -> stops.last().second
        else -> {
            val upper = stops.last { it.first >= value }
            val lower = stops.first { it.first <= value }
            if (upper.first == lower.first) upper.second
            else lerp(lower.second, upper.second, (value - lower.first).toFloat() / (upper.first - lower.first))
        }
    }
    return lerp(status.neutral, color, confidence.coerceIn(0f, 1f))
}

@Composable
@ReadOnlyComposable
internal fun toneColor(tone: PetTone?): Color = toneColor(tone?.tone, tone?.confidence ?: 1f)

/** The face follows the state, so it can never look sad while the colour says fine. */
internal fun moodForState(state: PetHealthState): PetMood = when (state) {
    PetHealthState.THRIVING -> PetMood.HAPPY
    PetHealthState.STEADY, PetHealthState.RECOVERING -> PetMood.SMILE
    PetHealthState.DRIFTING, PetHealthState.OBSERVE -> PetMood.NEUTRAL
    PetHealthState.CONCERN, PetHealthState.URGENT -> PetMood.SAD
    PetHealthState.QUIET -> PetMood.UNKNOWN
}

/** The face, ring fill and spoken label all follow the state; the tone number is never shown. */
internal fun PetHealthState.moodState(tone: Int? = null): PetMoodState =
    PetMoodState(moodForState(this), tone, ringFill = ringFill, stateLabel = label)

/**
 * Care is owner effort, not pet health, so it never borrows the health warning colours:
 * amber and red stay reserved for how the pet is doing. Low effort is calm blue-violet.
 */
@Composable
@ReadOnlyComposable
internal fun careBandColor(band: CareBand): Color {
    val status = FursightTheme.colors
    return when (band) {
        CareBand.EXCELLENT -> status.success
        CareBand.GOOD -> MaterialTheme.colorScheme.primary
        CareBand.NEEDS_CONSISTENCY, CareBand.FALLING_BEHIND -> status.info
    }
}

@Composable
@ReadOnlyComposable
internal fun careBandContainer(band: CareBand): Color {
    val status = FursightTheme.colors
    return when (band) {
        CareBand.EXCELLENT -> status.successContainer
        CareBand.GOOD -> MaterialTheme.colorScheme.primaryContainer
        CareBand.NEEDS_CONSISTENCY, CareBand.FALLING_BEHIND -> status.infoContainer
    }
}

@Composable
@ReadOnlyComposable
internal fun moodColor(mood: PetMood): Color {
    val status = FursightTheme.colors
    return when (mood) {
        PetMood.HAPPY -> status.success
        PetMood.SMILE -> MaterialTheme.colorScheme.primary
        PetMood.NEUTRAL -> status.warning
        PetMood.SAD -> status.attention
        PetMood.UNKNOWN -> status.neutral
    }
}

private fun healthLime(dark: Boolean) = if (dark) Color(0xFFB5D77A) else Color(0xFF7CB342)
private fun healthYellow(dark: Boolean) = if (dark) Color(0xFFF2D06B) else Color(0xFFD9A400)
private fun healthOrange(dark: Boolean) = if (dark) Color(0xFFF4A574) else Color(0xFFE0682A)

/**
 * One colour per pet state (owner decision, 2026-11-13), taken from the same health palette as
 * the tone, so every state the carousel ranks differently also looks different. Recovering is
 * blue because getting better is neither a shade of good nor of bad; Quiet is grey (unknown).
 */
@Composable
@ReadOnlyComposable
internal fun petStateColor(state: PetHealthState): Color {
    val status = FursightTheme.colors
    val dark = status.isDark
    return when (state) {
        PetHealthState.THRIVING -> status.success
        PetHealthState.STEADY -> healthLime(dark)
        PetHealthState.DRIFTING -> healthYellow(dark)
        PetHealthState.OBSERVE -> status.warning
        PetHealthState.CONCERN -> healthOrange(dark)
        PetHealthState.URGENT -> status.attention
        PetHealthState.RECOVERING -> status.info
        PetHealthState.QUIET -> status.neutral
    }
}

internal fun moodDescription(state: PetMoodState): String = state.stateLabel?.let { label ->
    "Health state: $label"
} ?: when (state.mood) {
    PetMood.HAPPY -> "Wellness ${state.score}, thriving"
    PetMood.SMILE -> "Wellness ${state.score}, fair"
    PetMood.NEUTRAL -> "Wellness ${state.score}, observe"
    PetMood.SAD -> "Wellness ${state.score}, needs attention"
    PetMood.UNKNOWN -> "No wellness score yet"
}

/**
 * Progress ring that fills to [progress] (0 to 1) and animates unless motion is reduced.
 * A [dashedTrack] marks an unknown value (a Quiet pet) instead of an empty score.
 */
@Composable
internal fun ScoreRing(
    progress: Float,
    color: Color,
    size: Dp,
    strokeWidth: Dp,
    modifier: Modifier = Modifier,
    dashedTrack: Boolean = false,
    content: @Composable () -> Unit = {}
) {
    val motion = rememberAmbientMotionEnabled()
    val animated by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(if (motion) 650 else 0),
        label = "Score ring"
    )
    val track = MaterialTheme.colorScheme.outlineVariant
    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(size)) {
            val stroke = strokeWidth.toPx()
            val inset = stroke / 2f
            val arcSize = Size(this.size.width - stroke, this.size.height - stroke)
            val trackStyle = if (dashedTrack) {
                Stroke(stroke, pathEffect = PathEffect.dashPathEffect(floatArrayOf(stroke * 1.4f, stroke * 1.2f)))
            } else {
                Stroke(stroke)
            }
            drawArc(track, 0f, 360f, false, Offset(inset, inset), arcSize, style = trackStyle)
            if (animated > 0f) {
                drawArc(
                    color, -90f, 360f * animated, false, Offset(inset, inset), arcSize,
                    style = Stroke(stroke, cap = StrokeCap.Round)
                )
            }
        }
        content()
    }
}

@Composable
internal fun ScoreRingNumber(
    score: Int?,
    color: Color,
    size: Dp,
    strokeWidth: Dp,
    fontSize: TextUnit,
    modifier: Modifier = Modifier
) {
    ScoreRing(
        progress = (score ?: 0) / 100f,
        color = color,
        size = size,
        strokeWidth = strokeWidth,
        modifier = modifier
    ) {
        Text(
            text = score?.toString() ?: "--",
            fontSize = fontSize,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

/** The pet's mood face: a ring for the score and a hand-drawn face for the mood. */
@Composable
internal fun PetMoodFace(
    state: PetMoodState,
    modifier: Modifier = Modifier,
    size: Dp = 58.dp,
    color: Color = moodColor(state.mood)
) {
    val ink = MaterialTheme.colorScheme.onSurface
    val description = moodDescription(state)
    ScoreRing(
        progress = state.ringFill ?: ((state.score ?: 0) / 100f),
        color = color,
        size = size,
        strokeWidth = 5.dp,
        modifier = modifier.semantics { contentDescription = description },
        dashedTrack = state.ringFill == 0f
    ) {
        Canvas(modifier = Modifier.size(size * 0.52f)) {
            val w = this.size.width
            val stroke = Stroke(width = w * 0.085f, cap = StrokeCap.Round)
            val faceColor = if (state.mood == PetMood.UNKNOWN) ink.copy(alpha = 0.45f) else color
            drawCircle(faceColor, radius = w * 0.46f, style = stroke)
            val eyeY = w * 0.40f
            val eyeRadius = w * 0.055f
            drawCircle(faceColor, eyeRadius, Offset(w * 0.35f, eyeY))
            drawCircle(faceColor, eyeRadius, Offset(w * 0.65f, eyeY))
            val mouth = Path()
            when (state.mood) {
                PetMood.HAPPY -> {
                    mouth.moveTo(w * 0.28f, w * 0.58f)
                    mouth.quadraticTo(w * 0.5f, w * 0.86f, w * 0.72f, w * 0.58f)
                    mouth.close()
                    drawPath(mouth, faceColor)
                }
                PetMood.SMILE -> {
                    mouth.arcTo(Rect(w * 0.32f, w * 0.46f, w * 0.68f, w * 0.72f), 20f, 140f, true)
                    drawPath(mouth, faceColor, style = stroke)
                }
                PetMood.NEUTRAL, PetMood.UNKNOWN -> {
                    drawLine(faceColor, Offset(w * 0.34f, w * 0.66f), Offset(w * 0.66f, w * 0.66f),
                        strokeWidth = stroke.width, cap = StrokeCap.Round)
                }
                PetMood.SAD -> {
                    mouth.arcTo(Rect(w * 0.32f, w * 0.62f, w * 0.68f, w * 0.88f), 200f, 140f, true)
                    drawPath(mouth, faceColor, style = stroke)
                }
            }
        }
    }
}

/** Fourteen-day line, oldest on the left. Days outside the selected window are faded. */
@Composable
internal fun WellnessSparkline(
    dailyScores: List<Int?>,
    windowDays: Int,
    endColor: Color,
    modifier: Modifier = Modifier
) {
    val line = MaterialTheme.colorScheme.onSurfaceVariant
    val grid = MaterialTheme.colorScheme.outlineVariant
    Canvas(modifier = modifier.fillMaxWidth().height(56.dp)) {
        val values = dailyScores.reversed().map { it ?: 0 }
        if (values.isEmpty()) return@Canvas
        val step = if (values.size > 1) size.width / (values.size - 1) else 0f
        fun y(v: Int) = size.height - 6.dp.toPx() - (v / 100f) * (size.height - 12.dp.toPx())
        drawLine(grid, Offset(0f, y(50)), Offset(size.width, y(50)), strokeWidth = 1.dp.toPx())
        val path = Path()
        values.forEachIndexed { i, v ->
            val x = i * step
            if (i == 0) path.moveTo(x, y(v)) else path.lineTo(x, y(v))
        }
        drawPath(path, line.copy(alpha = 0.7f), style = Stroke(1.6.dp.toPx(), cap = StrokeCap.Round))
        values.forEachIndexed { i, v ->
            val fromEnd = values.lastIndex - i
            val inWindow = fromEnd < windowDays
            val isToday = fromEnd == 0
            drawCircle(
                color = if (isToday) endColor else line,
                radius = if (isToday) 4.5.dp.toPx() else 2.6.dp.toPx(),
                center = Offset(i * step, y(v)),
                alpha = if (inWindow) 1f else 0.3f
            )
        }
    }
}
