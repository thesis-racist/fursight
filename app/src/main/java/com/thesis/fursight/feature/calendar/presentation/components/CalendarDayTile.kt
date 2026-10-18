package com.thesis.fursight.feature.calendar.presentation.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.thesis.fursight.core.ui.theme.FursightTheme
import com.thesis.fursight.feature.calendar.presentation.state.CalendarMarker
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val Coral: Color @Composable @ReadOnlyComposable get() = FursightTheme.colors.attention
private val Violet: Color @Composable @ReadOnlyComposable get() = FursightTheme.colors.info
private val SpokenDate = DateTimeFormatter.ofPattern("EEEE, MMMM d", Locale.getDefault())

@Composable
internal fun CalendarDayTile(
    date: LocalDate,
    inMonth: Boolean,
    selected: Boolean,
    markers: Set<CalendarMarker>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val background by animateColorAsState(
        if (selected) colors.primary else Color.Transparent,
        animationSpec = tween(160), label = "Selected calendar date"
    )
    val scale by animateFloatAsState(if (selected) 1f else 0.96f,
        animationSpec = tween(160), label = "Calendar date size")
    val spoken = buildString {
        append(date.format(SpokenDate))
        if (selected) append(", selected")
        if (markers.isNotEmpty()) append(", ${markers.size} event types")
    }
    Column(
        modifier = modifier.fillMaxWidth().height(52.dp)
            .semantics { contentDescription = spoken }
            .clickable(enabled = inMonth, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Box(Modifier.size(36.dp).graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(CircleShape).background(background), contentAlignment = Alignment.Center) {
            Text(date.dayOfMonth.toString(), style = MaterialTheme.typography.bodyMedium,
                color = when {
                    selected -> colors.onPrimary
                    inMonth -> colors.onSurface
                    else -> colors.onSurfaceVariant.copy(alpha = 0.42f)
                }, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            listOf(CalendarMarker.CARE, CalendarMarker.LOG, CalendarMarker.NOTE)
                .filter { it in markers && inMonth }
                .forEach { marker ->
                    Box(Modifier.size(5.dp).clip(CircleShape).background(when (marker) {
                        CalendarMarker.CARE -> Coral
                        CalendarMarker.LOG -> colors.primary
                        CalendarMarker.NOTE -> Violet
                    }))
                }
        }
    }
}
