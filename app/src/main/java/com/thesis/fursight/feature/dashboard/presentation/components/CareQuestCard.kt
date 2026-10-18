package com.thesis.fursight.feature.dashboard.presentation.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.thesis.fursight.feature.dashboard.presentation.state.CareQuest
import com.thesis.fursight.feature.dashboard.presentation.state.CareQuestStage
import com.thesis.fursight.core.ui.theme.rememberAmbientMotionEnabled
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

@Composable
internal fun CareQuestCard(
    quests: List<CareQuest>,
    petPhotos: Map<String, String?>,
    onTrackCount: Int,
    today: LocalDate,
    isLoading: Boolean,
    hasError: Boolean
) {
    val colors = MaterialTheme.colorScheme
    val motionEnabled = rememberAmbientMotionEnabled()
    var expanded by rememberSaveable { mutableStateOf(false) }
    val reviewCount = quests.count { it.stage == CareQuestStage.REVIEW || it.stage == CareQuestStage.TODAY }
    val comingUpCount = quests.count { it.stage == CareQuestStage.UPCOMING }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.45f)),
        shadowElevation = 3.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text("Reminders", style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold, color = colors.onSurface)
                Text("Care quests", style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant)
            }
            QuestTrail(
                hasReview = reviewCount > 0,
                hasUpcoming = comingUpCount > 0,
                onTrackCount = onTrackCount
            )
            when {
                quests.isNotEmpty() -> {
                    QuestInfoRow(quests.first(), petPhotos[quests.first().petId], today)
                    AnimatedVisibility(
                        visible = expanded,
                        enter = fadeIn(tween(if (motionEnabled) 180 else 0)) +
                            expandVertically(tween(if (motionEnabled) 260 else 0)),
                        exit = fadeOut(tween(if (motionEnabled) 120 else 0)) +
                            shrinkVertically(tween(if (motionEnabled) 220 else 0))
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            quests.drop(1).forEach { quest ->
                                QuestInfoRow(quest, petPhotos[quest.petId], today)
                            }
                        }
                    }
                    if (quests.size > 1) {
                        TextButton(
                            onClick = { expanded = !expanded },
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        ) {
                            Text(if (expanded) "Show less" else "View all " + quests.size.toString())
                            Icon(
                                if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = null
                            )
                        }
                    }
                }
                isLoading -> Text("Checking care dates and pet updates…",
                    style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                else -> Text(
                    "No reminders right now. Care dates and pet updates will appear here automatically.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant
                )
            }
            if (hasError) {
                Text(
                    "Scheduled dates could not be refreshed. Pet care hints are still shown.",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun QuestTrail(hasReview: Boolean, hasUpcoming: Boolean, onTrackCount: Int) {
    val colors = MaterialTheme.colorScheme
    val dark = colors.background.luminance() < 0.5f
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        QuestTrailNode(
            icon = Icons.Default.Pets,
            label = "Review now",
            active = hasReview,
            tint = if (dark) Color(0xFFFF8A7B) else Color(0xFFC85647)
        )
        DottedTrail(modifier = Modifier.weight(1f).padding(top = 18.dp))
        QuestTrailNode(
            icon = Icons.Default.CalendarMonth,
            label = "Coming up",
            active = hasUpcoming,
            tint = if (dark) Color(0xFFBBAEFF) else Color(0xFF7869C8)
        )
        DottedTrail(modifier = Modifier.weight(1f).padding(top = 18.dp))
        QuestTrailNode(
            icon = Icons.Default.CheckCircle,
            label = "On track",
            active = onTrackCount > 0,
            tint = colors.primary
        )
    }
}

@Composable
private fun QuestTrailNode(
    icon: ImageVector,
    label: String,
    active: Boolean,
    tint: Color
) {
    val colors = MaterialTheme.colorScheme
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Surface(
            shape = CircleShape,
            color = if (active) tint.copy(alpha = 0.20f) else colors.surfaceContainerLow,
            border = BorderStroke(1.dp, if (active) tint.copy(alpha = 0.72f) else colors.outlineVariant)
        ) {
            Box(modifier = Modifier.size(36.dp), contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null,
                    tint = if (active) tint else colors.onSurfaceVariant,
                    modifier = Modifier.size(19.dp))
            }
        }
        Text(label, modifier = Modifier.padding(top = 4.dp),
            style = MaterialTheme.typography.labelSmall,
            color = if (active) tint else colors.onSurfaceVariant)
    }
}

@Composable
private fun DottedTrail(modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(6) {
            Box(Modifier.size(3.dp).background(colors.outlineVariant, CircleShape))
        }
    }
}

@Composable
private fun QuestInfoRow(quest: CareQuest, photoUri: String?, today: LocalDate) {
    val colors = MaterialTheme.colorScheme
    val dark = colors.background.luminance() < 0.5f
    val accent = when (quest.stage) {
        CareQuestStage.REVIEW -> if (dark) Color(0xFFFF8A7B) else Color(0xFFC85647)
        CareQuestStage.TODAY -> if (dark) Color(0xFFFFC46A) else Color(0xFF9A6512)
        CareQuestStage.UPCOMING -> if (dark) Color(0xFFBBAEFF) else Color(0xFF7869C8)
        CareQuestStage.CHECK_IN -> colors.primary
    }
    val hasCareCue = quest.stage == CareQuestStage.REVIEW ||
        quest.stage == CareQuestStage.TODAY || quest.stage == CareQuestStage.CHECK_IN
    val pulse = careHintPulseState(hasCareCue)
    Surface(
        modifier = Modifier.fillMaxWidth().drawWithContent {
            drawContent()
            if (hasCareCue && pulse.value > 0f) {
                val inset = 2.dp.toPx()
                drawRoundRect(
                    color = accent.copy(alpha = 0.25f * pulse.value),
                    topLeft = Offset(inset, inset),
                    size = Size(size.width - inset * 2f, size.height - inset * 2f),
                    cornerRadius = CornerRadius(16.dp.toPx()),
                    style = Stroke(width = 6.dp.toPx())
                )
            }
        },
        shape = RoundedCornerShape(17.dp),
        color = colors.surfaceContainerLowest,
        border = BorderStroke(1.5.dp, accent.copy(alpha = if (hasCareCue) 0.72f else 0.42f))
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(shape = RoundedCornerShape(12.dp), color = accent.copy(alpha = 0.12f)) {
                Box(
                    modifier = Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    if (photoUri.isNullOrBlank()) {
                        Icon(
                            if (quest.isScheduled) Icons.Default.CalendarMonth else Icons.Default.Pets,
                            contentDescription = null, tint = accent, modifier = Modifier.size(22.dp)
                        )
                    } else {
                        AsyncImage(
                            model = photoUri,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    quest.petName + " · " + quest.title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    questStatus(quest, today),
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                    maxLines = 1
                )
                if (quest.detail.isNotBlank()) {
                    Text(
                        quest.detail,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

private fun questStatus(quest: CareQuest, today: LocalDate): String {
    val status = when {
        !quest.isScheduled -> when (quest.stage) {
            CareQuestStage.REVIEW -> "Suggested review"
            CareQuestStage.CHECK_IN -> "Suggested check-in"
            else -> "Care suggestion"
        }
        quest.dueOn == null -> "Scheduled care"
        quest.dueOn.isBefore(today) -> "Overdue · " + quest.dueOn.format(DateTimeFormatter.ofPattern("MMM d"))
        quest.dueOn == today -> "Due today"
        else -> quest.dueOn.format(DateTimeFormatter.ofPattern("MMM d")) + " · Coming up"
    }
    return status + (quest.dueTime?.let {
        " · " + it.format(
            DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(Locale.getDefault())
        )
    } ?: "")
}
