package com.thesis.fursight.feature.calendar.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.thesis.fursight.feature.calendar.presentation.state.CalendarMarker
import java.time.LocalDate
import java.time.YearMonth

@Composable
internal fun ModernCalendar(
    month: YearMonth,
    selected: LocalDate,
    markers: Map<LocalDate, Set<CalendarMarker>>,
    onSelect: (LocalDate) -> Unit
) {
    val start = month.atDay(1)
    val offset = start.dayOfWeek.value % 7
    val cells = ((offset + month.lengthOfMonth() + 6) / 7) * 7
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(Modifier.fillMaxWidth()) {
            listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat").forEach { day ->
                Box(Modifier.weight(1f).height(32.dp), contentAlignment = Alignment.Center) {
                    Text(day, style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        for (row in 0 until cells step 7) {
            Row(Modifier.fillMaxWidth()) {
                for (col in 0..6) {
                    val date = start.plusDays((row + col - offset).toLong())
                    CalendarDayTile(date = date, inMonth = YearMonth.from(date) == month,
                        selected = date == selected, markers = markers[date].orEmpty(),
                        onClick = { onSelect(date) }, modifier = Modifier.weight(1f))
                }
            }
        }
    }
}
