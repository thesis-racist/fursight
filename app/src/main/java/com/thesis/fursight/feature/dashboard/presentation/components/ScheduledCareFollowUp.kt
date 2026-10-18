package com.thesis.fursight.feature.dashboard.presentation.components

import android.app.DatePickerDialog
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EventRepeat
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.thesis.fursight.feature.dashboard.domain.model.CareFollowUpAction
import com.thesis.fursight.feature.dashboard.domain.model.UpcomingCare
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

private val CareDateFormat = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.getDefault())
private val CareTimeFormat = DateTimeFormatter
    .ofLocalizedTime(FormatStyle.SHORT)
    .withLocale(Locale.getDefault())

@Composable
internal fun ScheduledCareFollowUpSection(
    items: List<UpcomingCare>,
    today: LocalDate,
    onUpdate: (UpcomingCare) -> Unit
) {
    if (items.isEmpty()) return
    val colors = MaterialTheme.colorScheme
    var expanded by rememberSaveable { mutableStateOf(false) }
    val visibleItems = if (expanded) items else items.take(2)

    Column(
        modifier = Modifier.fillMaxWidth().animateContentSize(),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            Icon(Icons.Default.EventRepeat, contentDescription = null,
                tint = colors.primary, modifier = Modifier.size(19.dp))
            Text("Scheduled care", style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Text("${items.size}", style = MaterialTheme.typography.labelMedium,
                color = colors.onSurfaceVariant)
        }
        visibleItems.forEach { care ->
            val accent = when {
                care.dueOn.isBefore(today) -> colors.error
                care.dueOn == today -> colors.tertiary
                else -> colors.primary
            }
            val dueLabel = when {
                care.dueOn.isBefore(today) -> "Past due · ${care.dueOn.format(CareDateFormat)}"
                care.dueOn == today -> "Due today"
                else -> care.dueOn.format(CareDateFormat)
            } + (care.dueTime?.let { " · ${it.format(CareTimeFormat)}" } ?: "")
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = colors.surface,
                border = BorderStroke(1.dp, accent.copy(alpha = 0.28f)),
                shadowElevation = 2.dp
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(shape = RoundedCornerShape(14.dp),
                        color = accent.copy(alpha = 0.12f)) {
                        Icon(
                            if (care.recordType == "VET_VISIT") Icons.Default.MedicalServices
                            else Icons.Default.CalendarMonth,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.padding(11.dp).size(22.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(care.title, style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold, maxLines = 1,
                            overflow = TextOverflow.Ellipsis)
                        Text(dueLabel, style = MaterialTheme.typography.bodySmall,
                            color = accent, maxLines = 1)
                    }
                    TextButton(onClick = { onUpdate(care) }) { Text("Update") }
                }
            }
        }
        if (items.size > 2) {
            TextButton(onClick = { expanded = !expanded },
                modifier = Modifier.align(Alignment.CenterHorizontally)) {
                Text(if (expanded) "Show less" else "View all ${items.size}")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ScheduledCareOutcomeSheet(
    care: UpcomingCare,
    today: LocalDate,
    isSaving: Boolean,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onSave: (CareFollowUpAction, String, LocalDate?) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    var action by remember(care.id) { mutableStateOf(CareFollowUpAction.COMPLETED) }
    var outcome by remember(care.id) { mutableStateOf("") }
    var newDueOn by remember(care.id) { mutableStateOf<LocalDate?>(null) }
    val canSave = outcome.trim().length in 1..1_200 &&
        (action == CareFollowUpAction.COMPLETED || newDueOn?.isBefore(today) == false)

    ModalBottomSheet(
        onDismissRequest = { if (!isSaving) onDismiss() },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                .imePadding().navigationBarsPadding().padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(15.dp)
        ) {
            Text("Update scheduled care", style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold)
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(care.title, style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold)
                Text("Scheduled ${care.dueOn.format(CareDateFormat)}" +
                    (care.dueTime?.let { " · ${it.format(CareTimeFormat)}" } ?: ""),
                    style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                if (care.notes.isNotBlank()) {
                    Text(care.notes, style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                FilterChip(
                    selected = action == CareFollowUpAction.COMPLETED,
                    onClick = { action = CareFollowUpAction.COMPLETED },
                    enabled = !isSaving,
                    label = { Text("Completed") },
                    leadingIcon = { Icon(Icons.Default.CheckCircle, contentDescription = null,
                        modifier = Modifier.size(17.dp)) }
                )
                FilterChip(
                    selected = action == CareFollowUpAction.RESCHEDULED,
                    onClick = { action = CareFollowUpAction.RESCHEDULED },
                    enabled = !isSaving,
                    label = { Text("Not done") },
                    leadingIcon = { Icon(Icons.Default.EventRepeat, contentDescription = null,
                        modifier = Modifier.size(17.dp)) }
                )
            }
            OutlinedTextField(
                value = outcome,
                onValueChange = { if (it.length <= 1_200) outcome = it },
                modifier = Modifier.fillMaxWidth(),
                enabled = !isSaving,
                label = { Text("What happened?") },
                placeholder = { Text(if (action == CareFollowUpAction.COMPLETED)
                    "Describe the care given or visit outcome"
                    else "Why wasn't it done?") },
                minLines = 3,
                maxLines = 5,
                supportingText = { Text("${outcome.length}/1200") }
            )
            AnimatedVisibility(action == CareFollowUpAction.RESCHEDULED) {
                OutlinedButton(
                    onClick = {
                        val initial = newDueOn ?: care.dueOn.takeIf { !it.isBefore(today) }
                            ?: today.plusDays(1)
                        DatePickerDialog(
                            context,
                            { _, year, month, day -> newDueOn = LocalDate.of(year, month + 1, day) },
                            initial.year,
                            initial.monthValue - 1,
                            initial.dayOfMonth
                        ).apply {
                            datePicker.minDate = today.atStartOfDay(ZoneId.systemDefault())
                                .toInstant().toEpochMilli()
                        }.show()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !isSaving
                ) {
                    Icon(Icons.Default.CalendarMonth, contentDescription = null,
                        modifier = Modifier.size(18.dp))
                    Text(newDueOn?.let { "  New date · ${it.format(CareDateFormat)}" }
                        ?: "  Choose a new date")
                }
            }
            errorMessage?.let { message ->
                Text(message, style = MaterialTheme.typography.bodySmall, color = colors.error)
            }
            Button(
                onClick = { onSave(action, outcome.trim(), newDueOn.takeIf {
                    action == CareFollowUpAction.RESCHEDULED
                }) },
                modifier = Modifier.fillMaxWidth(),
                enabled = canSave && !isSaving
            ) {
                if (isSaving) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp, color = Color.White)
                } else {
                    Text(if (action == CareFollowUpAction.COMPLETED)
                        "Save completed care" else "Save & reschedule")
                }
            }
        }
    }
}
