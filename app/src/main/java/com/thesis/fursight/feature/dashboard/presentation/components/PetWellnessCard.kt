package com.thesis.fursight.feature.dashboard.presentation.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.MonitorWeight
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Vaccines
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thesis.fursight.core.ui.theme.FursightTheme
import com.thesis.fursight.feature.dashboard.presentation.state.DAILY_CHECK_COUNT
import com.thesis.fursight.feature.dashboard.presentation.state.MAX_WINDOW_DAYS
import com.thesis.fursight.feature.dashboard.presentation.state.PetCareScore
import com.thesis.fursight.feature.dashboard.presentation.state.PetTone
import com.thesis.fursight.feature.dashboard.presentation.state.ToneGrade
import com.thesis.fursight.feature.dashboard.presentation.state.WellnessFactor
import com.thesis.fursight.feature.dashboard.presentation.state.WellnessSummary
import com.thesis.fursight.feature.dashboard.presentation.state.WellnessWindow
import com.thesis.fursight.feature.dashboard.presentation.state.careBand
import com.thesis.fursight.feature.dashboard.presentation.state.completenessCap
import kotlin.math.abs

@Composable
internal fun PetWellnessCard(
    petName: String,
    summary: WellnessSummary,
    onWindowChange: (WellnessWindow) -> Unit,
    selectedFactor: WellnessFactor?,
    onFactorClick: (WellnessFactor) -> Unit,
    careScore: PetCareScore,
    showCareDetails: Boolean,
    onToggleCareDetails: () -> Unit,
    modifier: Modifier = Modifier,
    tone: PetTone? = null
) {
    val colors = MaterialTheme.colorScheme
    val status = FursightTheme.colors
    var showTrend by rememberSaveable { mutableStateOf(false) }
    val noScore = summary.score == null
    // Today's number can be held down by missing checks (the completeness cap), so it reads
    // "Incomplete". 7D and 14D average only logged days, so their number is health: they keep
    // the band and show how many days it rests on instead.
    val todayIncomplete = summary.window == WellnessWindow.TODAY && summary.isIncomplete
    val accent = when {
        noScore || todayIncomplete -> status.neutral
        else -> wellnessBandColor(summary.band)
    }
    val label = when {
        noScore && summary.window == WellnessWindow.TODAY -> "No checks today"
        noScore -> "No recent data"
        todayIncomplete -> "Incomplete"
        else -> summary.band?.label.orEmpty()
    }

    Surface(
        modifier = modifier.fillMaxWidth().testTag("pet_wellness_card"),
        shape = RoundedCornerShape(24.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.5f)),
        shadowElevation = 2.dp
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Wellness", style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                WindowSelector(summary.window, onWindowChange)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                ScoreRingNumber(
                    score = summary.score,
                    color = accent,
                    size = 80.dp,
                    strokeWidth = 8.dp,
                    fontSize = 26.sp,
                    modifier = Modifier.semantics {
                        contentDescription = summary.score?.let { "$petName's wellness $it, $label" }
                            ?: "$petName has no wellness score for this period"
                    }
                )
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Surface(shape = RoundedCornerShape(50), color = accent.copy(alpha = 0.14f)) {
                        Text(label, style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold, color = colors.onSurface,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp))
                    }
                    Text(confidenceText(summary), style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant)
                    trendText(summary)?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                    }
                }
            }
            summary.redFlag?.let { flag ->
                Note(
                    text = if (summary.window == WellnessWindow.TODAY) flag.message else "Today: ${flag.message}",
                    container = if (flag.isUrgent) status.attentionContainer else status.warningContainer,
                    content = if (flag.isUrgent) status.onAttentionContainer else status.onWarningContainer
                )
            }
            if (summary.silentDays >= 3) {
                Note(
                    text = "No logs for ${if (summary.silentDays >= 14) "14+" else summary.silentDays} days. " +
                        "The colour fades until $petName's next check, so log today to keep it current.",
                    container = status.warningContainer,
                    content = status.onWarningContainer
                )
            }
            gateText(summary)?.let {
                Note(text = it, container = colors.surfaceContainerHigh, content = colors.onSurfaceVariant)
            }
            tone?.let { ToneStrip(it) }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                WellnessFactor.entries.forEach { factor ->
                    FactorChip(
                        factor = factor,
                        value = summary.factors[factor] ?: 0,
                        selected = factor == selectedFactor,
                        onClick = { onFactorClick(factor) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            TextButton(onClick = { showTrend = !showTrend }, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                Text(if (showTrend) "Hide trend" else "Show trend")
                Icon(if (showTrend) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, contentDescription = null)
            }
            AnimatedVisibility(visible = showTrend) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Last 14 days", style = MaterialTheme.typography.labelMedium,
                        color = colors.onSurfaceVariant)
                    WellnessSparkline(summary.dailyScores, summary.window.days, accent)
                }
            }
            HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.6f))
            CareScoreRow(careScore, showCareDetails, onToggleCareDetails, petName)
        }
    }
}

@Composable
private fun WindowSelector(selected: WellnessWindow, onChange: (WellnessWindow) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(shape = RoundedCornerShape(14.dp), color = colors.surfaceContainerHigh) {
        Row(Modifier.padding(3.dp)) {
            WellnessWindow.entries.forEach { window ->
                val isSelected = window == selected
                Surface(
                    shape = RoundedCornerShape(11.dp),
                    color = if (isSelected) colors.surface else Color.Transparent,
                    shadowElevation = if (isSelected) 1.dp else 0.dp,
                    modifier = Modifier.selectable(
                        selected = isSelected,
                        role = Role.Tab,
                        onClick = { onChange(window) }
                    )
                ) {
                    Text(
                        window.label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (isSelected) colors.onSurface else colors.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun Note(text: String, container: Color, content: Color) {
    Surface(shape = RoundedCornerShape(14.dp), color = container, modifier = Modifier.fillMaxWidth()) {
        Text(text, style = MaterialTheme.typography.bodySmall, color = content,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp))
    }
}

private fun factorIcon(factor: WellnessFactor): ImageVector = when (factor) {
    WellnessFactor.APPETITE -> Icons.Rounded.Restaurant
    WellnessFactor.STOOL -> Icons.Rounded.Pets
    WellnessFactor.ENERGY -> Icons.Rounded.Bolt
    WellnessFactor.WEIGHT -> Icons.Rounded.MonitorWeight
    WellnessFactor.VACCINES -> Icons.Rounded.Vaccines
}

@Composable
private fun factorColor(value: Int): Color {
    val status = FursightTheme.colors
    return when {
        value >= 4 -> status.success
        value == 3 -> MaterialTheme.colorScheme.primary
        // Red is reserved for urgent signs (shown in the red-flag note), so low factors are amber.
        value in 1..2 -> status.warning
        else -> MaterialTheme.colorScheme.outlineVariant
    }
}

@Composable
private fun FactorChip(
    factor: WellnessFactor,
    value: Int,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val ring = factorColor(value)
    Column(
        modifier = modifier
            .selectable(selected = selected, role = Role.Checkbox, onClick = onClick)
            .semantics {
                contentDescription = "${factor.label} ${if (value == 0) unloggedLabel(factor) else "$value of 5"}. " +
                    if (selected) "Showing only ${factor.label} logs" else "Show ${factor.label} logs"
            }
            .padding(vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Box(
                Modifier.size(46.dp)
                    .background(if (selected) colors.primary.copy(alpha = 0.14f) else colors.surfaceContainerLow, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color.Transparent,
                    border = BorderStroke(3.dp, ring),
                    modifier = Modifier.size(46.dp)
                ) {}
                Icon(factorIcon(factor), contentDescription = null, tint = colors.onSurface,
                    modifier = Modifier.size(20.dp))
            }
            Surface(
                shape = CircleShape,
                color = colors.surface,
                border = BorderStroke(1.dp, colors.outlineVariant),
                modifier = Modifier.align(Alignment.BottomEnd).offset(x = 4.dp, y = 3.dp)
            ) {
                // "0" read as the worst grade; nothing logged is shown as a dash instead.
                Text(if (value == 0) "–" else value.toString(), style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
                    modifier = Modifier.widthIn(min = 18.dp).padding(horizontal = 4.dp, vertical = 1.dp))
            }
        }
        Text(factor.label, style = MaterialTheme.typography.labelSmall,
            color = if (selected) colors.primary else colors.onSurfaceVariant,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/**
 * Fourteen days of graded colour, oldest on the left, with today's state beside it. This is
 * where the live colour comes from: a pet drifting from green to lime shows the days that did it.
 */
@Composable
private fun ToneStrip(tone: PetTone) {
    val colors = MaterialTheme.colorScheme
    val stateColor = toneColor(tone)
    val stateText = tone.state.label + (tone.driver?.let { " · ${it.label.lowercase()}" } ?: "")
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Last 14 days", style = MaterialTheme.typography.labelMedium,
                color = colors.onSurfaceVariant, modifier = Modifier.weight(1f))
            Surface(shape = RoundedCornerShape(50), color = stateColor.copy(alpha = 0.16f)) {
                Text(stateText, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface, maxLines = 1,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp))
            }
        }
        Row(
            Modifier.fillMaxWidth().semantics {
                contentDescription = "Last 14 days of health colour. Today: $stateText"
            },
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            tone.days.reversed().forEachIndexed { index, grade ->
                val isToday = index == tone.days.lastIndex
                Box(
                    Modifier.weight(1f).height(if (isToday) 16.dp else 12.dp)
                        .align(Alignment.Bottom)
                        .background(
                            grade?.let { toneColor(gradeTone(it)) } ?: colors.surfaceContainerHigh,
                            RoundedCornerShape(4.dp)
                        )
                )
            }
        }
    }
}

private fun gradeTone(grade: ToneGrade): Int = when (grade) {
    ToneGrade.GREEN -> 92
    ToneGrade.LIME -> 72
    ToneGrade.AMBER -> 52
    ToneGrade.ORANGE -> 35
    ToneGrade.RED -> 10
}

private fun unloggedLabel(factor: WellnessFactor): String =
    if (factor == WellnessFactor.WEIGHT) "not measured against a breed range" else "not logged"

@Composable
private fun CareScoreRow(
    careScore: PetCareScore,
    expanded: Boolean,
    onToggle: () -> Unit,
    petName: String
) {
    val colors = MaterialTheme.colorScheme
    val band = careBand(careScore.score)
    val accent = careBandColor(band)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Surface(onClick = onToggle, color = Color.Transparent, shape = RoundedCornerShape(12.dp)) {
            Row(
                Modifier.fillMaxWidth().padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
                Column(Modifier.weight(1f)) {
                    Text("$petName's Care Score", style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold)
                    Text("How consistently you cared for $petName in the last 7 days",
                        style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                }
                Surface(shape = RoundedCornerShape(50), color = careBandContainer(band)) {
                    Text("${careScore.score} · ${band.label}", style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold, color = colors.onSurface, maxLines = 1,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                }
                Icon(if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "Hide Care Score details" else "Show Care Score details")
            }
        }
        AnimatedVisibility(visible = expanded) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                CarePart("Daily checks logged", "${careScore.coverage}%", careScore.coverage)
                CarePart("Follow-up after a concern",
                    careScore.followThrough?.let { "$it%" } ?: "Nothing to follow up", careScore.followThrough)
                CarePart("Scheduled care on time",
                    careScore.scheduledCare?.let { "$it%" } ?: "None due", careScore.scheduledCare)
            }
        }
    }
}

@Composable
private fun CarePart(label: String, value: String, percent: Int?) {
    val colors = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(Modifier.fillMaxWidth()) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant,
                modifier = Modifier.weight(1f))
            Text(value, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
        }
        if (percent != null) {
            Box(Modifier.fillMaxWidth().height(5.dp).background(colors.surfaceContainerHigh, RoundedCornerShape(50))) {
                Box(Modifier.fillMaxWidth(percent / 100f).height(5.dp)
                    .background(careBandColor(careBand(percent)), RoundedCornerShape(50)))
            }
        }
    }
}

private fun confidenceText(summary: WellnessSummary): String = when {
    summary.window == WellnessWindow.TODAY && summary.score == null ->
        "No checks logged today. Log appetite, stool or energy to see today's score."
    summary.window == WellnessWindow.TODAY ->
        "${summary.checksLoggedToday} of $DAILY_CHECK_COUNT daily checks logged. Weight and vaccines carry over."
    summary.score == null && summary.silentDays >= MAX_WINDOW_DAYS ->
        "Nothing logged in the last 14 days. Older logs no longer count."
    summary.score == null -> "Nothing logged in this period yet."
    else -> "Based on ${summary.daysLogged} of ${summary.window.days} days logged." +
        (if (summary.isIncomplete) " Log more days for a fuller picture." else "") +
        if (summary.window == WellnessWindow.FORTNIGHT) " Days 8 to 14 count half." else ""
}

private fun trendText(summary: WellnessSummary): String? {
    if (summary.window == WellnessWindow.TODAY) {
        // An unfinished day would compare missing logs against a full day, not health.
        if (summary.isIncomplete) return null
        val today = summary.dailyScores.getOrNull(0) ?: return null
        val yesterday = summary.dailyScores.getOrNull(1) ?: return null
        val delta = today - yesterday
        return "${if (delta > 0) "+" else ""}$delta vs yesterday"
    }
    val delta = summary.trendDelta ?: return null
    return when {
        abs(delta) <= 5 -> "Steady vs the week before"
        delta > 0 -> "Improving, +$delta vs the week before"
        else -> "Declining, $delta vs the week before"
    }
}

private fun gateText(summary: WellnessSummary): String? {
    if (summary.window != WellnessWindow.TODAY || !summary.isIncomplete) return null
    val cap = completenessCap(summary.checksLoggedToday) ?: return null
    val points = summary.uncappedPoints ?: return null
    val missing = DAILY_CHECK_COUNT - summary.checksLoggedToday
    return if (points > cap) {
        "Points add up to $points, capped at $cap because $missing daily check" +
            "${if (missing == 1) " is" else "s are"} missing. This reflects missing logs, not health."
    } else {
        "$missing daily check${if (missing == 1) " is" else "s are"} still missing today. " +
            "This reflects missing logs, not health."
    }
}
