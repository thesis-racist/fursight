package com.thesis.fursight.feature.calendar.presentation.components

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.text.format.DateFormat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.thesis.fursight.feature.calendar.domain.model.CalendarCareEdit
import com.thesis.fursight.feature.calendar.domain.model.PASSPORT_RECORD_TYPES
import com.thesis.fursight.feature.calendar.presentation.state.CalendarCareItem
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val EditTimeFormatter = DateTimeFormatter.ofPattern("h:mm a", Locale.getDefault())
private val EditDateFormatter = DateTimeFormatter.ofPattern("EEE, MMM d, yyyy", Locale.getDefault())

/** Edits a scheduled care date. Moving the date is how a date is rescheduled. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CalendarCareEditSheet(
    item: CalendarCareItem,
    petName: String,
    isSaving: Boolean,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onSave: (CalendarCareEdit) -> Unit
) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val today = LocalDate.now()
    val isPassportRecord = item.recordType in PASSPORT_RECORD_TYPES
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by rememberSaveable(item.id) { mutableStateOf(item.title) }
    var dateText by rememberSaveable(item.id) {
        mutableStateOf(maxOf(item.dueOn, today).toString())
    }
    var timeText by rememberSaveable(item.id) {
        mutableStateOf((item.dueTime ?: LocalTime.of(9, 0)).toString())
    }
    val date = runCatching { LocalDate.parse(dateText) }.getOrDefault(today)
    val time = runCatching { LocalTime.parse(timeText) }.getOrDefault(LocalTime.of(9, 0))
    val titleError = !isPassportRecord && title.trim().isEmpty()
    val canSave = !isSaving && !titleError && !date.isBefore(today)

    ModalBottomSheet(
        onDismissRequest = { if (!isSaving) onDismiss() },
        sheetState = sheetState,
        containerColor = colors.surface,
        tonalElevation = 0.dp
    ) {
        Column(
            Modifier.fillMaxWidth().imePadding().navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Edit care date", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(petName, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
            OutlinedTextField(
                value = title,
                onValueChange = { if (it.length <= 200) title = it },
                enabled = !isPassportRecord,
                label = { Text("What needs to happen?") },
                supportingText = {
                    when {
                        isPassportRecord -> Text("The name comes from the Care Passport record.")
                        titleError -> Text("Enter what needs to happen.")
                    }
                },
                isError = titleError,
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("calendar_edit_title"),
                shape = RoundedCornerShape(16.dp)
            )
            OutlinedButton(onClick = {
                DatePickerDialog(context, { _, year, month, day ->
                    dateText = LocalDate.of(year, month + 1, day).toString()
                }, date.year, date.monthValue - 1, date.dayOfMonth).apply {
                    datePicker.minDate = today.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
                }.show()
            }, modifier = Modifier.fillMaxWidth().testTag("calendar_edit_date"), shape = RoundedCornerShape(16.dp)) {
                Icon(Icons.Rounded.CalendarMonth, contentDescription = null)
                Text(date.format(EditDateFormatter), modifier = Modifier.padding(start = 8.dp))
                Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null, modifier = Modifier.padding(start = 8.dp))
            }
            OutlinedButton(onClick = {
                TimePickerDialog(context, { _, hour, minute ->
                    timeText = LocalTime.of(hour, minute).toString()
                }, time.hour, time.minute, DateFormat.is24HourFormat(context)).show()
            }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
                Icon(Icons.Rounded.AccessTime, contentDescription = null)
                Text(time.format(EditTimeFormatter), modifier = Modifier.padding(start = 8.dp))
            }
            if (errorMessage != null) {
                Text(errorMessage, color = colors.error, style = MaterialTheme.typography.bodySmall)
            }
            Button(
                onClick = {
                    onSave(
                        CalendarCareEdit(
                            careId = item.id,
                            title = if (isPassportRecord) null else title.trim(),
                            dueOn = date,
                            dueTime = time,
                            today = today
                        )
                    )
                },
                enabled = canSave,
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("calendar_edit_save"),
                shape = RoundedCornerShape(16.dp)
            ) {
                if (isSaving) {
                    CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(22.dp), color = colors.onPrimary)
                } else {
                    Text("Save changes", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

/** Confirms taking a date off the schedule; the wording depends on what happens to the record. */
@Composable
internal fun CalendarCareRemoveDialog(
    item: CalendarCareItem,
    petName: String,
    isSaving: Boolean,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val isPassportRecord = item.recordType in PASSPORT_RECORD_TYPES
    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        title = { Text("Remove “${item.title}”?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    if (isPassportRecord) {
                        "This takes the date off $petName's schedule, Home reminders and the Calendar. " +
                            "The Care Passport record stays."
                    } else {
                        "This deletes the care date for $petName. It disappears from the Calendar and " +
                            "Home reminders and can't be undone."
                    }
                )
                if (errorMessage != null) {
                    Text(errorMessage, color = colors.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm, enabled = !isSaving,
                modifier = Modifier.testTag("calendar_remove_confirm")) {
                Text(if (isPassportRecord) "Remove date" else "Delete", color = colors.error)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSaving) { Text("Cancel") }
        }
    )
}
