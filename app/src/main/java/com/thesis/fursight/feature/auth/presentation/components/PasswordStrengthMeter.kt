package com.thesis.fursight.feature.auth.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.thesis.fursight.core.security.PasswordStrength
import com.thesis.fursight.core.security.PasswordStrengthPolicy

private val MODERATE_COLOR = Color(0xFFFFC44D)
private val STRONG_COLOR = Color(0xFF4ADE80)

/** Pulls the meter toward the field above it (0.dp restores the form gap). */
private val FIELD_GAP_OFFSET = (-6).dp

/** Gap between the bar and the Weak/Moderate/Strong label. */
private val SEGMENT_LABEL_GAP = 4.dp

/** Bar row width as a fraction of the field width (1.0f = full width). */
private const val WIDTH_FRACTION = 1.0f

/**
 * Live password guidance: a length hint below the policy minimum,
 * otherwise a three-segment weak/moderate/strong meter.
 */
@Composable
internal fun PasswordStrengthMeter(
    password: String,
    modifier: Modifier = Modifier
) {
    if (password.isBlank()) return

    val strength = PasswordStrengthPolicy.evaluate(password)
    if (strength == null) {
        Text(
            text = PasswordStrengthPolicy.TOO_SHORT_MESSAGE,
            modifier = modifier.offset(y = FIELD_GAP_OFFSET),
            color = Color.White.copy(alpha = 0.7f),
            style = MaterialTheme.typography.bodySmall
        )
        return
    }

    val color = when (strength) {
        PasswordStrength.WEAK -> AUTH_ERROR_COLOR
        PasswordStrength.MODERATE -> MODERATE_COLOR
        PasswordStrength.STRONG -> STRONG_COLOR
    }
    val label = when (strength) {
        PasswordStrength.WEAK -> "Weak"
        PasswordStrength.MODERATE -> "Moderate"
        PasswordStrength.STRONG -> "Strong"
    }
    val filledSegments = when (strength) {
        PasswordStrength.WEAK -> 1
        PasswordStrength.MODERATE -> 2
        PasswordStrength.STRONG -> 3
    }

    Column(
        modifier = modifier.offset(y = FIELD_GAP_OFFSET),
        verticalArrangement = Arrangement.spacedBy(SEGMENT_LABEL_GAP)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(WIDTH_FRACTION),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            repeat(3) { index ->
                val segmentColor = if (index < filledSegments) {
                    color
                } else {
                    Color.White.copy(alpha = 0.15f)
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(4.dp)
                        .background(
                            color = segmentColor,
                            shape = RoundedCornerShape(2.dp)
                        )
                )
            }
        }

        Text(
            text = label,
            color = color,
            style = MaterialTheme.typography.bodySmall
        )
    }
}
