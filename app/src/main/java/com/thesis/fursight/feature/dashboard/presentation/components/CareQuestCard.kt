package com.thesis.fursight.feature.dashboard.presentation.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.PriorityHigh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.thesis.fursight.core.ui.theme.FursightTheme
import com.thesis.fursight.core.ui.theme.rememberAmbientMotionEnabled
import com.thesis.fursight.feature.dashboard.presentation.state.CareQuest
import com.thesis.fursight.feature.dashboard.presentation.state.CareQuestKind
import com.thesis.fursight.feature.dashboard.presentation.state.CareQuestStage
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

private const val VISIBLE_QUESTS = 4

/** Home reminders: today's quests and nearby care dates, ranked by the Wellness and Care Scores. */
@Composable
internal fun CareQuestCard(
    quests: List<CareQuest>,
    petPhotos: Map<String, String?>,
    today: LocalDate,
    isLoading: Boolean,
    hasError: Boolean,
    onQuestAction: (CareQuest) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val motionEnabled = rememberAmbientMotionEnabled()
    var expanded by rememberSaveable { mutableStateOf(false) }
    var checksExpanded by rememberSaveable { mutableStateOf(false) }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.45f)),
        shadowElevation = 3.dp
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Reminders", style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold, color = colors.onSurface)
                    Text("Today's quests and care dates", style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant)
                }
                if (quests.isNotEmpty()) {
                    Surface(shape = RoundedCornerShape(50), color = colors.surfaceContainerHigh) {
                        Text("${quests.size} open", style = MaterialTheme.typography.labelMedium,
                            color = colors.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                    }
                }
            }
            when {
                quests.isNotEmpty() -> {
                    val rows = remember(quests) { groupQuestRows(quests) }
                    val rowContent: @Composable (QuestListRow) -> Unit = { row ->
                        when (row) {
                            is QuestListRow.Single ->
                                QuestRow(row.quest, petPhotos[row.quest.petId], today, onQuestAction)
                            is QuestListRow.Checks -> DailyChecksGroupRow(
                                quests = row.quests,
                                petPhotos = petPhotos,
                                expanded = checksExpanded,
                                onToggle = { checksExpanded = !checksExpanded },
                                today = today,
                                onQuestAction = onQuestAction
                            )
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        rows.take(VISIBLE_QUESTS).forEach { rowContent(it) }
                    }
                    AnimatedVisibility(
                        visible = expanded && rows.size > VISIBLE_QUESTS,
                        enter = fadeIn(tween(if (motionEnabled) 180 else 0)) +
                            expandVertically(tween(if (motionEnabled) 260 else 0)),
                        exit = fadeOut(tween(if (motionEnabled) 120 else 0)) +
                            shrinkVertically(tween(if (motionEnabled) 220 else 0))
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            rows.drop(VISIBLE_QUESTS).forEach { rowContent(it) }
                        }
                    }
                    if (rows.size > VISIBLE_QUESTS) {
                        TextButton(
                            onClick = { expanded = !expanded },
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        ) {
                            Text(if (expanded) "Show less" else "View all ${rows.size}")
                            Icon(if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = null)
                        }
                    }
                }
                isLoading -> Text("Checking care dates and pet updates…",
                    style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                else -> Text(
                    "All caught up. Great day for your pets!",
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

/** Red is reserved for urgent concerns; one-off concerns and overdue dates are amber. */
@Composable
private fun questAccent(quest: CareQuest): Color {
    val status = FursightTheme.colors
    return when {
        quest.isUrgent -> status.attention
        quest.stage == CareQuestStage.REVIEW || quest.stage == CareQuestStage.TODAY -> status.warning
        quest.stage == CareQuestStage.UPCOMING -> status.info
        else -> MaterialTheme.colorScheme.primary
    }
}

@Composable
private fun QuestRow(
    quest: CareQuest,
    photoUri: String?,
    today: LocalDate,
    onQuestAction: (CareQuest) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val accent = questAccent(quest)
    val isDate = quest.kind == CareQuestKind.CARE_DATE
    Surface(
        onClick = { onQuestAction(quest) },
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = colors.surfaceContainerLow,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(contentAlignment = Alignment.BottomEnd) {
                Surface(shape = CircleShape, color = accent.copy(alpha = 0.14f)) {
                    Box(Modifier.size(44.dp).clip(CircleShape), contentAlignment = Alignment.Center) {
                        if (photoUri.isNullOrBlank()) {
                            Icon(questIcon(quest.kind), contentDescription = null, tint = accent,
                                modifier = Modifier.size(22.dp))
                        } else {
                            AsyncImage(model = photoUri, contentDescription = null,
                                contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                        }
                    }
                }
                if (!photoUri.isNullOrBlank()) {
                    Surface(shape = CircleShape, color = accent) {
                        Icon(questIcon(quest.kind), contentDescription = null, tint = colors.surface,
                            modifier = Modifier.padding(3.dp).size(12.dp))
                    }
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    if (isDate) "${quest.title} · ${quest.petName}" else quest.title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    questStatus(quest, today),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (quest.stage == CareQuestStage.REVIEW || quest.stage == CareQuestStage.TODAY)
                        accent else colors.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = if (isDate) "Open in Calendar" else "Open ${quest.petName}'s profile",
                tint = colors.onSurfaceVariant
            )
        }
    }
}

internal sealed interface QuestListRow {
    data class Single(val quest: CareQuest) : QuestListRow
    data class Checks(val quests: List<CareQuest>) : QuestListRow
}

/**
 * With many pets, identical "Log X's daily checks" rows used to push concerns and dates out of
 * view. Two or more are grouped into one row at the first one's rank. The weakest pet keeps its
 * own row because it carries a reason ("Your weakest pet").
 */
internal fun groupQuestRows(quests: List<CareQuest>): List<QuestListRow> {
    val groupable = quests.filter { it.kind == CareQuestKind.DAILY_CHECKS && !it.isWeakestPet }
    if (groupable.size < 2) return quests.map { QuestListRow.Single(it) }
    val firstGrouped = groupable.first()
    return quests.mapNotNull { quest ->
        when {
            quest === firstGrouped -> QuestListRow.Checks(groupable)
            quest in groupable -> null
            else -> QuestListRow.Single(quest)
        }
    }
}

@Composable
private fun DailyChecksGroupRow(
    quests: List<CareQuest>,
    petPhotos: Map<String, String?>,
    expanded: Boolean,
    onToggle: () -> Unit,
    today: LocalDate,
    onQuestAction: (CareQuest) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val accent = colors.primary
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Surface(
            onClick = onToggle,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = colors.surfaceContainerLow,
            border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
        ) {
            Row(
                modifier = Modifier.padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PetAvatarStack(quests.map { petPhotos[it.petId] }, accent)
                Column(modifier = Modifier.weight(1f)) {
                    Text("Daily checks · ${quests.size} pets left", style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold, color = colors.onSurface)
                    Text(quests.joinToString(", ") { it.petName }, style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Icon(
                    if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "Hide pets" else "Show each pet",
                    tint = colors.onSurfaceVariant
                )
            }
        }
        AnimatedVisibility(visible = expanded) {
            Column(
                modifier = Modifier.padding(start = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                quests.forEach { QuestRow(it, petPhotos[it.petId], today, onQuestAction) }
            }
        }
    }
}

@Composable
private fun PetAvatarStack(photos: List<String?>, accent: Color) {
    val shown = photos.take(3)
    Box(Modifier.size(width = (44 + (shown.size - 1) * 16).dp, height = 44.dp)) {
        shown.forEachIndexed { index, uri ->
            Surface(
                shape = CircleShape,
                color = accent.copy(alpha = 0.14f),
                border = BorderStroke(2.dp, MaterialTheme.colorScheme.surface),
                modifier = Modifier.padding(start = (index * 16).dp).size(44.dp)
            ) {
                Box(Modifier.fillMaxSize().clip(CircleShape), contentAlignment = Alignment.Center) {
                    if (uri.isNullOrBlank()) {
                        Icon(Icons.Rounded.Checklist, contentDescription = null, tint = accent,
                            modifier = Modifier.size(20.dp))
                    } else {
                        AsyncImage(model = uri, contentDescription = null,
                            contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    }
                }
            }
        }
    }
}

private fun questIcon(kind: CareQuestKind) = when (kind) {
    CareQuestKind.CONCERN -> Icons.Rounded.PriorityHigh
    CareQuestKind.CARE_DATE -> Icons.Rounded.CalendarMonth
    CareQuestKind.DAILY_CHECKS -> Icons.Rounded.Checklist
}

private fun questStatus(quest: CareQuest, today: LocalDate): String {
    if (quest.kind != CareQuestKind.CARE_DATE) {
        return if (quest.isUrgent) "Urgent · ${quest.detail}" else quest.detail
    }
    val dueOn = quest.dueOn ?: return quest.detail
    val date = when {
        dueOn == today -> "Due today"
        dueOn.isBefore(today) -> quest.detail
        else -> dueOn.format(DateTimeFormatter.ofPattern("EEE, MMM d", Locale.getDefault()))
    }
    return date + (quest.dueTime?.let {
        " · " + it.format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(Locale.getDefault()))
    } ?: "")
}
