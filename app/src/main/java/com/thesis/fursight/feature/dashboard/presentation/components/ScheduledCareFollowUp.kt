package com.thesis.fursight.feature.dashboard.presentation.components

import android.app.DatePickerDialog
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EventBusy
import androidx.compose.material.icons.rounded.EventRepeat
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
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

/** What the owner decides to do with a scheduled care item. */
internal enum class ScheduledCareChoice { COMPLETED, NOT_DONE, REMOVE }

/** Completed needs a note; Not done needs a note and a new date; Remove needs only a confirmation. */
internal fun canSubmitScheduledCare(
    choice: ScheduledCareChoice,
    outcome: String,
    newDueOn: LocalDate?,
    today: LocalDate
): Boolean = when (choice) {
    ScheduledCareChoice.COMPLETED -> outcome.trim().length in 1..1_200
    ScheduledCareChoice.NOT_DONE -> outcome.trim().length in 1..1_200 && newDueOn?.isBefore(today) == false
    ScheduledCareChoice.REMOVE -> true
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ScheduledCareOutcomeSheet(
    care: UpcomingCare,
    today: LocalDate,
    isSaving: Boolean,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onSave: (CareFollowUpAction, String, LocalDate?) -> Unit,
    onRemove: () -> Unit = {}
) {
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    var choice by remember(care.id) { mutableStateOf(ScheduledCareChoice.COMPLETED) }
    var outcome by remember(care.id) { mutableStateOf("") }
    var newDueOn by remember(care.id) { mutableStateOf<LocalDate?>(null) }
    var confirmRemove by remember(care.id) { mutableStateOf(false) }
    val canSubmit = canSubmitScheduledCare(choice, outcome, newDueOn, today)
    val removing = choice == ScheduledCareChoice.REMOVE

    ModalBottomSheet(
        onDismissRequest = { if (!isSaving) onDismiss() },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                .imePadding().navigationBarsPadding().padding(horizontal = 20.dp, vertical = 12.dp)
                .animateContentSize(),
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
            Column(
                modifier = Modifier.selectableGroup(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CareChoiceCard(
                    title = "Completed",
                    subtitle = "It was done. Add what happened.",
                    icon = Icons.Rounded.CheckCircle,
                    accent = colors.primary,
                    selected = choice == ScheduledCareChoice.COMPLETED,
                    enabled = !isSaving,
                    onClick = { choice = ScheduledCareChoice.COMPLETED }
                )
                CareChoiceCard(
                    title = "Not done",
                    subtitle = "Pick a new date for it.",
                    icon = Icons.Rounded.EventRepeat,
                    accent = colors.tertiary,
                    selected = choice == ScheduledCareChoice.NOT_DONE,
                    enabled = !isSaving,
                    onClick = { choice = ScheduledCareChoice.NOT_DONE }
                )
                CareChoiceCard(
                    title = "Remove from schedule",
                    subtitle = "No longer needed. Take it off Home and the Calendar.",
                    icon = Icons.Rounded.EventBusy,
                    accent = colors.error,
                    selected = removing,
                    enabled = !isSaving,
                    onClick = { choice = ScheduledCareChoice.REMOVE }
                )
            }
            AnimatedVisibility(!removing) {
                OutlinedTextField(
                    value = outcome,
                    onValueChange = { if (it.length <= 1_200) outcome = it },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !isSaving,
                    shape = RoundedCornerShape(16.dp),
                    label = { Text("What happened?") },
                    placeholder = { Text(if (choice == ScheduledCareChoice.COMPLETED)
                        "Describe the care given or visit outcome"
                        else "Why wasn't it done?") },
                    minLines = 3,
                    maxLines = 5,
                    supportingText = { Text("${outcome.length}/1200") }
                )
            }
            AnimatedVisibility(choice == ScheduledCareChoice.NOT_DONE) {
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
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = RoundedCornerShape(16.dp),
                    enabled = !isSaving
                ) {
                    Icon(Icons.Rounded.CalendarMonth, contentDescription = null,
                        modifier = Modifier.size(20.dp))
                    Text(newDueOn?.let { "  New date · ${it.format(CareDateFormat)}" }
                        ?: "  Choose a new date",
                        style = MaterialTheme.typography.labelLarge)
                }
            }
            AnimatedVisibility(removing) {
                Text(
                    "${care.title} will be taken off the schedule, so Home, the Calendar and " +
                        "reminders stop showing it. You will be asked to confirm.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant
                )
            }
            errorMessage?.let { message ->
                Text(message, style = MaterialTheme.typography.bodySmall, color = colors.error)
            }
            Button(
                onClick = {
                    when (choice) {
                        ScheduledCareChoice.REMOVE -> confirmRemove = true
                        ScheduledCareChoice.COMPLETED ->
                            onSave(CareFollowUpAction.COMPLETED, outcome.trim(), null)
                        ScheduledCareChoice.NOT_DONE ->
                            onSave(CareFollowUpAction.RESCHEDULED, outcome.trim(), newDueOn)
                    }
                },
                modifier = Modifier.fillMaxWidth().height(54.dp),
                shape = RoundedCornerShape(16.dp),
                enabled = canSubmit && !isSaving,
                colors = if (removing) {
                    ButtonDefaults.buttonColors(
                        containerColor = colors.error,
                        contentColor = colors.onError
                    )
                } else {
                    ButtonDefaults.buttonColors()
                }
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = if (removing) colors.onError else colors.onPrimary
                    )
                } else {
                    if (removing) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null,
                            modifier = Modifier.size(20.dp))
                    }
                    Text(
                        when (choice) {
                            ScheduledCareChoice.COMPLETED -> "Save completed care"
                            ScheduledCareChoice.NOT_DONE -> "Save & reschedule"
                            ScheduledCareChoice.REMOVE -> "  Remove from schedule"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }

    if (confirmRemove) {
        AlertDialog(
            onDismissRequest = { confirmRemove = false },
            icon = { Icon(Icons.Rounded.EventBusy, contentDescription = null, tint = colors.error) },
            title = { Text("Remove this scheduled care?") },
            text = {
                Text(
                    "${care.title} on ${care.dueOn.format(CareDateFormat)} will be removed from " +
                        "the schedule. This can't be undone."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        confirmRemove = false
                        onRemove()
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.error,
                        contentColor = colors.onError
                    )
                ) { Text("Remove") }
            },
            dismissButton = {
                TextButton(onClick = { confirmRemove = false }) { Text("Keep it") }
            }
        )
    }
}

/** A large, clearly tappable choice row: the whole card is the touch target. */
@Composable
private fun CareChoiceCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val container by animateColorAsState(
        // Opaque tint: a see-through container lets the elevation shadow show as grey.
        if (selected) accent.copy(alpha = 0.10f).compositeOver(colors.surface) else colors.surfaceContainerLowest,
        label = "Care choice container"
    )
    // The Surface owns the click so the ripple and focus highlight follow the rounded shape.
    Surface(
        selected = selected,
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth().heightIn(min = 68.dp)
            .semantics { role = Role.RadioButton },
        shape = RoundedCornerShape(18.dp),
        color = container,
        border = BorderStroke(if (selected) 2.dp else 1.dp,
            if (selected) accent else colors.outlineVariant),
        shadowElevation = if (selected) 2.dp else 0.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(shape = CircleShape, color = accent.copy(alpha = 0.14f)) {
                Icon(icon, contentDescription = null, tint = accent,
                    modifier = Modifier.padding(9.dp).size(22.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (selected) accent else colors.onSurface)
                Text(subtitle, style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            Icon(
                if (selected) Icons.Rounded.RadioButtonChecked else Icons.Rounded.RadioButtonUnchecked,
                contentDescription = null,
                tint = if (selected) accent else colors.outline
            )
        }
    }
}
