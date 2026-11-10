package com.thesis.fursight.feature.calendar.presentation.components

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.text.format.DateFormat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.thesis.fursight.core.model.Pet
import com.thesis.fursight.feature.calendar.domain.model.CalendarCareDraft
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private enum class CalendarAddType { CARE, NOTE }
private val CalendarTimeFormatter = DateTimeFormatter.ofPattern("h:mm a", Locale.getDefault())

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CalendarAddSheet(
    pets: List<Pet>,
    initialDate: LocalDate,
    isSaving: Boolean,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onSchedule: (CalendarCareDraft) -> Unit,
    onAddNote: (String, LocalDate, LocalTime, String) -> Unit,
    initialPetId: String? = null
) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var type by rememberSaveable { mutableStateOf(CalendarAddType.CARE) }
    var petId by rememberSaveable {
        mutableStateOf(initialPetId?.takeIf { id -> pets.any { it.id == id } } ?: pets.firstOrNull()?.id.orEmpty())
    }
    var dateText by rememberSaveable { mutableStateOf(initialDate.toString()) }
    var timeText by rememberSaveable { mutableStateOf(LocalTime.of(9, 0).toString()) }
    var title by rememberSaveable { mutableStateOf("") }
    var details by rememberSaveable { mutableStateOf("") }
    var isVetVisit by rememberSaveable { mutableStateOf(false) }
    var petMenu by remember { mutableStateOf(false) }
    val date = runCatching { LocalDate.parse(dateText) }.getOrDefault(initialDate)
    val time = runCatching { LocalTime.parse(timeText) }.getOrDefault(LocalTime.of(9, 0))
    val selectedPet = pets.firstOrNull { it.id == petId }
    val canSave = petId.isNotBlank() && !isSaving && when (type) {
        CalendarAddType.CARE -> title.trim().isNotEmpty() && !date.isBefore(LocalDate.now())
        CalendarAddType.NOTE -> details.trim().isNotEmpty()
    }

    ModalBottomSheet(onDismissRequest = { if (!isSaving) onDismiss() },
        sheetState = sheetState, containerColor = colors.surface, tonalElevation = 0.dp) {
        Column(
            Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Add to calendar", style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                FilterChip(selected = type == CalendarAddType.CARE,
                    onClick = { type = CalendarAddType.CARE }, label = { Text("Care date") })
                FilterChip(selected = type == CalendarAddType.NOTE,
                    onClick = { type = CalendarAddType.NOTE }, label = { Text("Note") },
                    modifier = Modifier.testTag("calendar_note_mode"))
            }
            ExposedDropdownMenuBox(expanded = petMenu, onExpandedChange = { petMenu = !petMenu }) {
                OutlinedTextField(value = selectedPet?.name.orEmpty(), onValueChange = {}, readOnly = true,
                    label = { Text("Pet") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = petMenu) },
                    modifier = Modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                        .fillMaxWidth(), shape = RoundedCornerShape(16.dp))
                ExposedDropdownMenu(expanded = petMenu, onDismissRequest = { petMenu = false }) {
                    pets.forEach { pet ->
                        DropdownMenuItem(text = { Text(pet.name) }, onClick = {
                            petId = pet.id
                            petMenu = false
                        })
                    }
                }
            }
            OutlinedButton(onClick = {
                DatePickerDialog(context, { _, year, month, day ->
                    dateText = LocalDate.of(year, month + 1, day).toString()
                }, date.year, date.monthValue - 1, date.dayOfMonth).apply {
                    if (type == CalendarAddType.CARE) {
                        datePicker.minDate = LocalDate.now().atStartOfDay(ZoneId.systemDefault())
                            .toInstant().toEpochMilli()
                    }
                }.show()
            }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
                Icon(Icons.Rounded.CalendarMonth, contentDescription = null)
                Text(date.format(DateTimeFormatter.ofPattern("EEE, MMM d, yyyy", Locale.getDefault())),
                    modifier = Modifier.padding(start = 8.dp))
                Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null,
                    modifier = Modifier.padding(start = 8.dp))
            }
            OutlinedButton(onClick = {
                TimePickerDialog(context, { _, hour, minute ->
                    timeText = LocalTime.of(hour, minute).toString()
                }, time.hour, time.minute, DateFormat.is24HourFormat(context)).show()
            }, modifier = Modifier.fillMaxWidth().testTag("calendar_time_button"),
                shape = RoundedCornerShape(16.dp)) {
                Icon(Icons.Rounded.AccessTime, contentDescription = null)
                Text(time.format(CalendarTimeFormatter), modifier = Modifier.padding(start = 8.dp))
            }
            if (type == CalendarAddType.CARE) {
                OutlinedTextField(value = title, onValueChange = { if (it.length <= 200) title = it },
                    label = { Text("What needs to happen?") }, placeholder = { Text("e.g. Vaccine booster") },
                    singleLine = true, modifier = Modifier.fillMaxWidth()
                        .testTag("calendar_title_input"), shape = RoundedCornerShape(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    FilterChip(selected = !isVetVisit, onClick = { isVetVisit = false },
                        label = { Text("Care reminder") })
                    FilterChip(selected = isVetVisit, onClick = { isVetVisit = true },
                        label = { Text("Vet visit") })
                }
            }
            OutlinedTextField(value = details, onValueChange = {
                if (it.length <= (if (type == CalendarAddType.NOTE) 2_000 else 5_000)) details = it
            }, label = { Text(if (type == CalendarAddType.NOTE) "Note" else "Details (optional)") },
                minLines = 3, maxLines = 5, modifier = Modifier.fillMaxWidth()
                    .testTag("calendar_details_input"),
                shape = RoundedCornerShape(16.dp))
            if (type == CalendarAddType.CARE) {
                Surface(color = colors.primary.copy(alpha = 0.08f),
                    shape = RoundedCornerShape(14.dp)) {
                    Text("A care reminder uses the date you choose. FurSight won't guess a medical schedule.",
                        modifier = Modifier.padding(12.dp), style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant)
                }
            }
            if (errorMessage != null) Text(errorMessage, color = colors.error,
                style = MaterialTheme.typography.bodySmall)
            Button(onClick = {
                if (type == CalendarAddType.CARE) {
                    onSchedule(CalendarCareDraft(petId, title.trim(), date, details.trim(), isVetVisit, time))
                } else {
                    onAddNote(petId, date, time, details.trim())
                }
            }, enabled = canSave, modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = colors.primary)) {
                if (isSaving) CircularProgressIndicator(strokeWidth = 2.dp,
                    modifier = Modifier.size(22.dp), color = colors.onPrimary)
                else Text(if (type == CalendarAddType.CARE) "Save care date" else "Save note",
                    fontWeight = FontWeight.Bold)
            }
        }
    }
}
