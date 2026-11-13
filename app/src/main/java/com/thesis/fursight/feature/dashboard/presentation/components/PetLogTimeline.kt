package com.thesis.fursight.feature.dashboard.presentation.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EventRepeat
import androidx.compose.material.icons.rounded.MonitorWeight
import androidx.compose.material.icons.rounded.NoteAlt
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Vaccines
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.thesis.fursight.core.ui.theme.FursightTheme
import com.thesis.fursight.core.model.LogEntry
import com.thesis.fursight.core.model.LogType
import com.thesis.fursight.core.model.Species
import com.thesis.fursight.core.ui.logging.appetiteIcon
import com.thesis.fursight.core.ui.logging.dailyCheckLabel
import com.thesis.fursight.core.ui.logging.energyEmotionIcon
import com.thesis.fursight.core.ui.logging.formatLogTime
import com.thesis.fursight.core.ui.logging.isSavedCheckLabel
import com.thesis.fursight.core.ui.logging.stoolIcon
import com.thesis.fursight.feature.dashboard.presentation.state.appetitePoints
import com.thesis.fursight.feature.dashboard.presentation.state.energyPoints
import com.thesis.fursight.feature.dashboard.presentation.state.stoolPoints
import androidx.compose.ui.graphics.Color
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
internal fun PetLogDateHeader(date: LocalDate, today: LocalDate) {
    val colors = MaterialTheme.colorScheme
    val label = when (date) {
        today -> "Today"
        today.minusDays(1) -> "Yesterday"
        else -> date.format(DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.getDefault()))
    }
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(50),
            color = colors.primary.copy(alpha = 0.10f),
            border = BorderStroke(1.dp, colors.primary.copy(alpha = 0.17f))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Rounded.CalendarToday, contentDescription = null,
                    modifier = Modifier.size(14.dp), tint = colors.primary)
                Text(label, style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold, color = colors.primary)
            }
        }
        if (date == today || date == today.minusDays(1)) {
            Text(date.format(DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.getDefault())),
                style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
        }
    }
}

@Composable
internal fun PetLogTimelineCard(
    log: LogEntry,
    petSpecies: Species,
    highlighted: Boolean,
    resolved: Boolean,
    onViewFollowUp: (() -> Unit)?,
    onReview: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    highlightUrgent: Boolean = true
) {
    val colors = MaterialTheme.colorScheme
    val accent = when {
        highlighted && !resolved && highlightUrgent -> colors.error
        highlighted && !resolved -> FursightTheme.colors.warning
        isScheduledCareOutcome(log) -> colors.tertiary
        log.type == LogType.VACCINE || log.type == LogType.DEWORM -> colors.tertiary
        else -> logGradeColor(log) ?: colors.primary
    }
    val pulse = careHintPulse(highlighted && !resolved)
    // Daily checks and weight change their value; passport-linked and care notes edit the note.
    val valueEditable = log.type in setOf(LogType.APPETITE, LogType.STOOL, LogType.ENERGY, LogType.WEIGHT)
    val editLabel = if (valueEditable) "Edit log" else "Edit note"
    val revealWidthPx = with(LocalDensity.current) { 112.dp.toPx() }
    var actionsExpanded by remember(log.id) { mutableStateOf(false) }
    val swipeOffsetPx by animateFloatAsState(
        targetValue = if (actionsExpanded) -revealWidthPx else 0f,
        animationSpec = tween(220),
        label = "Log actions reveal"
    )
    val icon = if (isScheduledCareOutcome(log)) Icons.Rounded.EventRepeat else logTypeIcon(log.type)
    val iconRes = when (log.type) {
        LogType.APPETITE -> appetiteIcon(log.categoryCode, log.note)
        LogType.STOOL -> stoolIcon(log.categoryCode, log.note)
        LogType.ENERGY -> energyEmotionIcon(log.categoryCode, log.note, petSpecies)
        else -> null
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier.size(42.dp).graphicsLayer {
                    scaleX = 1f + pulse * 0.10f
                    scaleY = 1f + pulse * 0.10f
                }.background(accent.copy(alpha = 0.14f + pulse * 0.12f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                if (iconRes != null) {
                    Image(painter = painterResource(iconRes), contentDescription = null,
                        modifier = Modifier.size(27.dp))
                } else {
                    Icon(icon, contentDescription = null, tint = accent,
                        modifier = Modifier.size(23.dp))
                }
            }
            Box(modifier = Modifier.padding(top = 4.dp).size(width = 2.dp, height = 82.dp)
                .background(accent.copy(alpha = 0.2f), CircleShape))
        }
        Box(modifier = Modifier.weight(1f).clipToBounds()) {
            Row(
                modifier = Modifier.align(Alignment.CenterEnd),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(15.dp),
                    color = colors.primaryContainer
                ) {
                    IconButton(
                        onClick = {
                            actionsExpanded = false
                            onEdit()
                        },
                        enabled = actionsExpanded,
                        modifier = Modifier.size(52.dp)
                    ) {
                        Icon(if (valueEditable) Icons.Rounded.Edit else Icons.Rounded.NoteAlt,
                            contentDescription = editLabel,
                            tint = colors.onPrimaryContainer)
                    }
                }
                Surface(
                    shape = RoundedCornerShape(15.dp),
                    color = colors.errorContainer
                ) {
                    IconButton(
                        onClick = {
                            actionsExpanded = false
                            onDelete()
                        },
                        enabled = actionsExpanded,
                        modifier = Modifier.size(52.dp)
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete log",
                            tint = colors.onErrorContainer)
                    }
                }
            }
            Surface(
            modifier = Modifier.fillMaxWidth()
                .graphicsLayer { translationX = swipeOffsetPx }
                .semantics {
                    customActions = buildList {
                        if (highlighted && !resolved) add(CustomAccessibilityAction("Review and log a new update") {
                            onReview()
                            true
                        })
                        add(CustomAccessibilityAction(editLabel) { onEdit(); true })
                        add(CustomAccessibilityAction("Delete log") { onDelete(); true })
                    }
                },
            shape = RoundedCornerShape(18.dp),
            color = colors.surface,
            border = BorderStroke(1.dp, accent.copy(alpha = if (highlighted && !resolved) 0.45f + pulse * 0.4f else 0.17f)),
            shadowElevation = if (highlighted && !resolved) 5.dp else 2.dp
        ) {
            Column(
                modifier = Modifier.background(
                    Brush.horizontalGradient(
                        listOf(accent.copy(alpha = if (highlighted && !resolved) 0.08f else 0.035f), colors.surface)
                    )
                ).padding(13.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text((if (isScheduledCareOutcome(log)) "Care follow-up" else log.type.displayName()) +
                        " · " + formatLogTime(log),
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.onSurfaceVariant,
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (resolved) {
                        if (onViewFollowUp != null) {
                            Surface(
                                onClick = onViewFollowUp,
                                shape = RoundedCornerShape(50),
                                color = colors.primary.copy(alpha = 0.11f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null,
                                        tint = colors.primary, modifier = Modifier.size(13.dp))
                                    Text("Resolved · View", style = MaterialTheme.typography.labelSmall,
                                        color = colors.primary, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    } else if (highlighted) {
                        TextButton(onClick = onReview) {
                            Text("Review", style = MaterialTheme.typography.labelSmall,
                                color = accent, fontWeight = FontWeight.Bold)
                        }
                    } else if (log.respondsToLogId != null) {
                        Text("Follow-up", style = MaterialTheme.typography.labelSmall,
                            color = colors.primary, fontWeight = FontWeight.SemiBold)
                    }
                    IconButton(
                        onClick = { actionsExpanded = !actionsExpanded },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(Icons.Rounded.Edit,
                            contentDescription = if (actionsExpanded) "Hide log actions" else "Show log actions",
                            modifier = Modifier.size(19.dp), tint = colors.onSurfaceVariant)
                    }
                }
                Text(logHeadline(log), style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold, color = colors.onSurface,
                    maxLines = 2, overflow = TextOverflow.Ellipsis)
                val notePreview = logNotePreview(log)
                if (notePreview != null) {
                    Text(notePreview,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant, maxLines = 2,
                        overflow = TextOverflow.Ellipsis)
                }
            }
            }
        }
    }
}

/**
 * Each daily check is tinted by its own grade, so the timeline shows a drift at a glance.
 * Red stays reserved for blood; every other low grade is amber.
 */
@Composable
private fun logGradeColor(log: LogEntry): Color? {
    val status = FursightTheme.colors
    val points = when (log.type) {
        LogType.APPETITE -> appetitePoints(log.categoryCode)
        LogType.STOOL -> stoolPoints(log.categoryCode)
        LogType.ENERGY -> energyPoints(log.categoryCode)
        else -> return null
    }
    return when {
        points == 0 -> null
        log.type == LogType.STOOL && log.categoryCode == "BLOOD_PRESENT" -> status.attention
        points >= 4 -> status.success
        points == 3 -> MaterialTheme.colorScheme.primary
        else -> status.warning
    }
}

private fun logTypeIcon(type: LogType): ImageVector = when (type) {
    LogType.APPETITE -> Icons.Rounded.Restaurant
    LogType.STOOL -> Icons.Rounded.Pets
    LogType.ENERGY -> Icons.Rounded.Bolt
    LogType.WEIGHT -> Icons.Rounded.MonitorWeight
    LogType.VACCINE, LogType.DEWORM -> Icons.Rounded.Vaccines
    LogType.NOTES -> Icons.Rounded.NoteAlt
}

internal fun logHeadline(log: LogEntry): String {
    val category = log.categoryCode?.replace('_', ' ')
        ?.lowercase(Locale.getDefault())
        ?.replaceFirstChar { it.titlecase(Locale.getDefault()) }
    return when (log.type) {
        LogType.WEIGHT -> log.numericValue?.let {
            String.format(Locale.US, "%.1f kg", it)
        } ?: "Measurement saved"
        LogType.VACCINE -> "Dose given"
        LogType.DEWORM -> "Treatment given"
        LogType.NOTES -> log.note.lineSequence().firstOrNull()?.take(70).orEmpty().ifBlank { "Note" }
        else -> dailyCheckLabel(log.type, log.categoryCode) ?: category ?: "Update recorded"
    }
}

internal fun isScheduledCareOutcome(log: LogEntry): Boolean =
    log.type == LogType.NOTES && log.note.startsWith("Care follow-up: ")

internal fun logNotePreview(log: LogEntry): String? {
    val raw = log.note.trim()
    if (raw.isBlank()) return null
    val extra = raw.substringAfter('•', missingDelimiterValue = "").trim()
    if (extra.isNotBlank()) return extra
    if (raw.equals(logHeadline(log), ignoreCase = true)) return null
    if (isSavedCheckLabel(log.type, log.categoryCode, raw)) return null
    if (log.type == LogType.VACCINE && raw.equals("Vaccinated today", ignoreCase = true)) return null
    if (log.type == LogType.DEWORM && raw.equals("Dewormed today", ignoreCase = true)) return null
    if (log.type == LogType.NOTES) {
        return raw.lineSequence().drop(1).joinToString(" ").trim().ifBlank { null }
    }
    if (log.type == LogType.WEIGHT && raw.contains(Regex("^\\d+(?:\\.\\d+)?\\s*kg$", RegexOption.IGNORE_CASE))) return null
    // Older appetite rows stored "Good (4/5)": the scale disagreed with the Wellness Score,
    // so the generated label is hidden and the headline (from category_code) is shown alone.
    if (raw.matches(Regex("^[A-Za-z ]+ \\(\\d/5\\)$"))) return null
    if (log.type == LogType.ENERGY && raw.endsWith("(dog)", ignoreCase = true)) return null
    if (log.type == LogType.ENERGY && raw.endsWith("(cat)", ignoreCase = true)) return null
    return raw
}
