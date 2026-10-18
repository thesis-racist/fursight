package com.thesis.fursight.feature.calendar.presentation.components

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.thesis.fursight.feature.calendar.presentation.state.CalendarMarker
import java.time.LocalDate
import java.time.YearMonth

@Composable
internal fun CalendarMonthCard(
    month: YearMonth,
    selectedDate: LocalDate,
    markers: Map<LocalDate, Set<CalendarMarker>>,
    onSelectDate: (LocalDate) -> Unit,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = colors.surface,
        shadowElevation = 5.dp,
        border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth().animateContentSize(tween(180))
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            MonthHeaderModern(month, onPreviousMonth, onNextMonth)
            ModernCalendar(
                month = month,
                selected = selectedDate,
                markers = markers,
                onSelect = onSelectDate
            )
        }
    }
}
