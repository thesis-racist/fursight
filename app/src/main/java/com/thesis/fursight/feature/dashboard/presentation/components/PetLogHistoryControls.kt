package com.thesis.fursight.feature.dashboard.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.thesis.fursight.core.model.LogEntry
import com.thesis.fursight.core.model.LogType
import com.thesis.fursight.feature.dashboard.presentation.state.PetLogDateWindow
import com.thesis.fursight.feature.dashboard.presentation.state.PetLogMonth
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private val monthFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault())

@Composable
internal fun PetLogHistoryMore(
    remainingCount: Int,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.primary.copy(alpha = 0.35f)),
        shadowElevation = 2.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(15.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier.size(42.dp).background(colors.primary.copy(alpha = 0.12f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.History, contentDescription = null, tint = colors.primary)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("Show earlier updates", style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold, color = colors.onSurface)
                Text("$remainingCount older ${if (remainingCount == 1) "entry" else "entries"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant)
            }
            Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = colors.primary)
        }
    }
}

@Composable
internal fun PetLogFindShortcut(onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.primary.copy(alpha = 0.32f)),
        shadowElevation = 7.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 15.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Icon(Icons.Rounded.Search, contentDescription = null,
                tint = colors.primary, modifier = Modifier.size(18.dp))
            Text("Find logs", style = MaterialTheme.typography.labelLarge,
                color = colors.onSurface, fontWeight = FontWeight.SemiBold)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PetLogHistoryFilterSheet(
    months: List<PetLogMonth>,
    selectedMonth: YearMonth?,
    dateWindow: PetLogDateWindow,
    type: LogType?,
    onApply: (YearMonth?, PetLogDateWindow, LogType?) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    var draftMonth by remember { mutableStateOf(selectedMonth) }
    var draftWindow by remember { mutableStateOf(dateWindow) }
    var draftType by remember { mutableStateOf(type) }
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Filter care history", style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold)
            Text("Find the updates you need.",
                style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)

            Text("When", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PetLogDateWindow.entries.forEach { option ->
                    FilterChip(
                        selected = draftWindow == option,
                        onClick = {
                            draftWindow = option
                            if (option != PetLogDateWindow.ANY) draftMonth = null
                        },
                        label = { Text(option.label) },
                        leadingIcon = if (draftWindow == option) {
                            { Icon(Icons.Rounded.Check, null, modifier = Modifier.size(16.dp)) }
                        } else null
                    )
                }
            }

            Text("Log type", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                (listOf<LogType?>(null) + LogType.entries).forEach { option ->
                    FilterChip(
                        selected = draftType == option,
                        onClick = { draftType = option },
                        label = { Text(option?.displayName() ?: "All types") },
                        leadingIcon = if (draftType == option) {
                            { Icon(Icons.Rounded.Check, null, modifier = Modifier.size(16.dp)) }
                        } else null
                    )
                }
            }

            Text("Browse by month", style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold)
            LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 230.dp)) {
                item {
                    MonthPickerRow("All months", months.sumOf { it.count }, draftMonth == null) {
                        draftMonth = null
                    }
                    HorizontalDivider(color = colors.outlineVariant)
                }
                items(months, key = { it.month.toString() }) { option ->
                    MonthPickerRow(option.month.format(monthFormatter), option.count,
                        draftMonth == option.month) {
                        draftMonth = option.month
                        draftWindow = PetLogDateWindow.ANY
                    }
                    HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.6f))
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                TextButton(onClick = {
                    draftMonth = null
                    draftWindow = PetLogDateWindow.ANY
                    draftType = null
                }) { Text("Reset") }
                Button(
                    onClick = { onApply(draftMonth, draftWindow, draftType) },
                    modifier = Modifier.weight(1f)
                ) { Text("Show updates") }
            }
        }
    }
}

@Composable
private fun MonthPickerRow(label: String, count: Int, selected: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(onClick = onClick, color = colors.surface) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 15.dp, horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) colors.primary else colors.onSurface)
            Text("$count", style = MaterialTheme.typography.labelLarge,
                color = colors.onSurfaceVariant)
        }
    }
}

@Composable
internal fun PetLogLinkedUpdateDialog(log: LogEntry, onDismiss: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.History, contentDescription = null, tint = colors.primary) },
        title = { Text("Follow-up update") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(log.date.format(DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.getDefault())),
                    style = MaterialTheme.typography.labelLarge, color = colors.onSurfaceVariant)
                Text(logHeadline(log), style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold)
                logNotePreview(log)?.let { note ->
                    Text(note, style = MaterialTheme.typography.bodyMedium)
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Done") } }
    )
}
