package com.thesis.fursight.feature.auth.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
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

/** Gap between checklist lines. */
private val CHECKLIST_ITEM_GAP = 2.dp

/** Empty-state checkbox marker size. */
private val CHECKBOX_SIZE = 14.dp

/** Gap between the checkbox marker and its label. */
private val CHECKBOX_LABEL_GAP = 6.dp

/**
 * Live password guidance: a three-segment weak/moderate/strong meter
 * once the password reaches the minimum length, plus the rule checklist.
 */
@Composable
internal fun PasswordStrengthMeter(
    password: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.offset(y = FIELD_GAP_OFFSET),
        verticalArrangement = Arrangement.spacedBy(SEGMENT_LABEL_GAP)
    ) {
        val strength = PasswordStrengthPolicy.evaluate(password)
        if (strength != null) {
            val color = when (strength) {
                PasswordStrength.WEAK -> authErrorColor()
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

            Row(
                modifier = Modifier.fillMaxWidth(WIDTH_FRACTION),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                repeat(3) { index ->
                    val segmentColor = if (index < filledSegments) {
                        color
                    } else {
                        MaterialTheme.colorScheme.outlineVariant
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
                modifier = Modifier.fillMaxWidth(WIDTH_FRACTION),
                textAlign = TextAlign.End,
                style = MaterialTheme.typography.bodySmall
            )
        }

        PasswordChecklist(password = password)
    }
}

@Composable
private fun PasswordChecklist(password: String) {
    if (password.isBlank()) return

    val items = PasswordStrengthPolicy.checklist(password)
    val visibleItems =
        if (password.length >= PasswordStrengthPolicy.MIN_LENGTH) {
            items
        } else {
            items.take(1)
        }

    Column(verticalArrangement = Arrangement.spacedBy(CHECKLIST_ITEM_GAP)) {
        visibleItems.forEach { item ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                CheckboxMarker(checked = item.satisfied)
                Spacer(modifier = Modifier.width(CHECKBOX_LABEL_GAP))
                Text(
                    text = item.label,
                    color = if (item.satisfied) {
                        STRONG_COLOR
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

@Composable
private fun CheckboxMarker(checked: Boolean) {
    val markerColor = if (checked) {
        STRONG_COLOR
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    val baseModifier = Modifier.size(CHECKBOX_SIZE)
    Box(
        modifier = if (checked) {
            baseModifier.background(
                color = markerColor,
                shape = RoundedCornerShape(3.dp)
            )
        } else {
            baseModifier.border(
                width = 1.5.dp,
                color = markerColor,
                shape = RoundedCornerShape(3.dp)
            )
        },
        contentAlignment = Alignment.Center,
        content = { }
    )
}
