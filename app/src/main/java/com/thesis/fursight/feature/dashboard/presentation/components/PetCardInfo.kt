package com.thesis.fursight.feature.dashboard.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.MonitorWeight
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.thesis.fursight.core.model.LogType
import com.thesis.fursight.core.ui.theme.FursightTheme
import com.thesis.fursight.core.util.formatPetAge
import com.thesis.fursight.feature.dashboard.presentation.state.DailyCheckMark
import com.thesis.fursight.feature.dashboard.presentation.state.PetCardBrief
import com.thesis.fursight.feature.dashboard.presentation.state.PetCardIcon
import com.thesis.fursight.feature.dashboard.presentation.state.PetCareCardState
import com.thesis.fursight.feature.dashboard.presentation.state.TodayChecks

/**
 * The bottom of the Home pet card: one slim, see-through strip so the photo stays the hero
 * (owner decision, 2026-11-13). It carries the name line, one short message and today's three
 * checks as small icons; a "›" shows that the whole card opens the pet's profile.
 */
@Composable
internal fun PetCardInfo(
    card: PetCareCardState,
    brief: PetCardBrief?,
    checks: TodayChecks?,
    accent: Color,
    onPhoto: Boolean,
    textColor: Color,
    subtleColor: Color
) {
    val colors = MaterialTheme.colorScheme
    val glass = if (onPhoto) Color.Black.copy(alpha = 0.30f) else colors.surface.copy(alpha = 0.62f)
    val glassEdge = if (onPhoto) Color.White.copy(alpha = 0.16f) else accent.copy(alpha = 0.22f)
    // A soft shadow keeps text readable on bright fur or sky without a solid background.
    val shadow = if (onPhoto) {
        TextStyle(shadow = Shadow(Color.Black.copy(alpha = 0.45f), Offset(0f, 1f), blurRadius = 6f))
    } else {
        TextStyle()
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = glass,
        border = BorderStroke(1.dp, glassEdge)
    ) {
        Row(
            modifier = Modifier.padding(start = 14.dp, end = 10.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Text(
                        card.pet.name,
                        style = MaterialTheme.typography.titleLarge.merge(shadow),
                        fontWeight = FontWeight.Bold,
                        color = textColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Text(
                        listOf(card.pet.breed.trim(), formatPetAge(card.pet.birthDateMillis))
                            .filter { it.isNotBlank() }.joinToString(" · "),
                        style = MaterialTheme.typography.labelMedium.merge(shadow),
                        color = subtleColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(bottom = 3.dp)
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        briefIcon(brief?.icon),
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        brief?.title ?: card.headline,
                        style = MaterialTheme.typography.bodyMedium.merge(shadow),
                        fontWeight = FontWeight.SemiBold,
                        color = textColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                checks?.let { today -> TodayCheckIcons(today, accent, onPhoto) }
            }
            Surface(
                shape = CircleShape,
                color = if (onPhoto) Color.White.copy(alpha = 0.22f) else accent.copy(alpha = 0.14f),
                border = BorderStroke(
                    1.dp,
                    if (onPhoto) Color.White.copy(alpha = 0.30f) else accent.copy(alpha = 0.30f)
                )
            ) {
                Icon(
                    Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = if (onPhoto) Color.White else accent,
                    modifier = Modifier.padding(8.dp).size(24.dp)
                )
            }
        }
    }
}

/** Today's appetite, stool and energy as three small icons: green done, state colour off, grey missing. */
@Composable
private fun TodayCheckIcons(checks: TodayChecks, accent: Color, onPhoto: Boolean) {
    val success = FursightTheme.colors.success
    val missingTint = if (onPhoto) Color.White.copy(alpha = 0.60f) else MaterialTheme.colorScheme.outline
    val spoken = checks.entries.joinToString(", ") { (type, mark) ->
        val name = checkName(type)
        when (mark) {
            DailyCheckMark.DONE -> "$name done"
            DailyCheckMark.OFF -> "$name a little off"
            DailyCheckMark.MISSING -> "$name not logged"
        }
    }
    Row(
        modifier = Modifier.padding(top = 2.dp).clearAndSetSemantics {
            contentDescription = "Today: $spoken"
        },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        checks.entries.forEach { (type, mark) ->
            val tint = when (mark) {
                DailyCheckMark.DONE -> success
                DailyCheckMark.OFF -> accent
                DailyCheckMark.MISSING -> missingTint
            }
            Surface(
                shape = CircleShape,
                color = tint.copy(alpha = if (mark == DailyCheckMark.MISSING) 0.10f else 0.24f),
                border = BorderStroke(1.dp, tint.copy(alpha = if (mark == DailyCheckMark.MISSING) 0.35f else 0.70f))
            ) {
                Icon(
                    checkIcon(type),
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.padding(4.dp).size(13.dp)
                )
            }
        }
    }
}

private fun checkName(type: LogType): String = when (type) {
    LogType.APPETITE -> "Appetite"
    LogType.STOOL -> "Stool"
    else -> "Energy"
}

private fun checkIcon(type: LogType): ImageVector = when (type) {
    LogType.APPETITE -> Icons.Rounded.Restaurant
    LogType.STOOL -> Icons.Rounded.Pets
    else -> Icons.Rounded.Bolt
}

private fun briefIcon(icon: PetCardIcon?): ImageVector = when (icon) {
    PetCardIcon.APPETITE -> Icons.Rounded.Restaurant
    PetCardIcon.STOOL -> Icons.Rounded.Pets
    PetCardIcon.ENERGY -> Icons.Rounded.Bolt
    PetCardIcon.WEIGHT -> Icons.Rounded.MonitorWeight
    PetCardIcon.CARE -> Icons.Rounded.EventAvailable
    PetCardIcon.CHECKS -> Icons.Rounded.Checklist
    PetCardIcon.DONE, null -> Icons.Rounded.TaskAlt
}

/** What the Home pet cards show beyond the care card itself: the short message and today's checks. */
internal class PetCardExtras(
    val briefs: Map<String, PetCardBrief> = emptyMap(),
    val checks: Map<String, TodayChecks> = emptyMap()
)
