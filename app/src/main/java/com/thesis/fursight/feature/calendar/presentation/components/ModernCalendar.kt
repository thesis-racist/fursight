package com.thesis.fursight.feature.calendar.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.YearMonth

@Composable
fun ModernCalendar(
    month: YearMonth,
    selected: LocalDate,
    hasLog: (LocalDate) -> Boolean,
    onSelect: (LocalDate) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val first = month.atDay(1)
    val daysInMonth = month.lengthOfMonth()
    val startOffset = first.dayOfWeek.value % 7
    val totalCells = ((startOffset + daysInMonth + 6) / 7) * 7

    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            listOf("S", "M", "T", "W", "T", "F", "S").forEach {
                Box(
                    modifier = Modifier.size(44.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        for (row in 0 until totalCells step 7) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                for (col in 0..6) {
                    val cell = row + col
                    val dayNum = cell - startOffset + 1
                    val date = if (dayNum in 1..daysInMonth) month.atDay(dayNum) else null

                    CalendarDayTile(
                        dayNum = dayNum,
                        enabled = date != null,
                        selected = date == selected,
                        hasLog = date != null && hasLog(date),
                        onClick = { if (date != null) onSelect(date) }
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}