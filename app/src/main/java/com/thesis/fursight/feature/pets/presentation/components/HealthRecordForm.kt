package com.thesis.fursight.feature.pets.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Biotech
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.Healing
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.Medication
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.thesis.fursight.core.model.Pet
import com.thesis.fursight.feature.pets.domain.model.HealthRecord
import com.thesis.fursight.feature.pets.domain.model.HealthRecordType
import com.thesis.fursight.feature.pets.domain.model.HealthStatus
import com.thesis.fursight.feature.pets.domain.model.MAX_HEALTH_TITLE_LENGTH
import java.time.LocalDate
import java.util.UUID

internal fun HealthRecordType.icon(): ImageVector = when (this) {
    HealthRecordType.ILLNESS -> Icons.Rounded.Healing
    HealthRecordType.CHECKUP -> Icons.Rounded.HealthAndSafety
    HealthRecordType.MEDICATION -> Icons.Rounded.Medication
    HealthRecordType.LAB_RESULT -> Icons.Rounded.Biotech
    HealthRecordType.SURGERY -> Icons.Rounded.LocalHospital
}

private fun HealthRecordType.titleLabel(): String = when (this) {
    HealthRecordType.ILLNESS -> "Illness or problem"
    HealthRecordType.CHECKUP -> "Reason for the checkup"
    HealthRecordType.MEDICATION -> "Medicine name"
    HealthRecordType.LAB_RESULT -> "Test name"
    HealthRecordType.SURGERY -> "Operation"
}

private fun HealthRecordType.titleExample(): String = when (this) {
    HealthRecordType.ILLNESS -> "e.g. Skin allergy, Parvo, Kennel cough"
    HealthRecordType.CHECKUP -> "e.g. Annual wellness exam"
    HealthRecordType.MEDICATION -> "e.g. Amoxicillin"
    HealthRecordType.LAB_RESULT -> "e.g. Complete blood count"
    HealthRecordType.SURGERY -> "e.g. Spay, Dental cleaning"
}

private fun HealthRecordType.dateLabel(): String = when (this) {
    HealthRecordType.ILLNESS -> "When it started"
    HealthRecordType.MEDICATION -> "Started on"
    else -> "Date"
}

private fun HealthRecordType.notesLabel(): String = when (this) {
    HealthRecordType.ILLNESS -> "Symptoms and treatment"
    HealthRecordType.CHECKUP -> "Findings and vet's advice"
    HealthRecordType.MEDICATION -> "Instructions as prescribed by your vet"
    HealthRecordType.LAB_RESULT -> "Results"
    HealthRecordType.SURGERY -> "Details and recovery notes"
}

/**
 * Adds or edits a health history record. The fields follow the type: illnesses and
 * medication have an Ongoing / Recovered status, a checkup can set the next checkup date
 * (which appears in Reminders and the Calendar), medication has an end date.
 */
@Composable
internal fun HealthRecordForm(
    pet: Pet,
    record: HealthRecord?,
    initialType: HealthRecordType,
    isSaving: Boolean,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onSave: (HealthRecord) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val today = LocalDate.now()
    var type by rememberSaveable { mutableStateOf(record?.type ?: initialType) }
    var title by rememberSaveable { mutableStateOf(record?.title.orEmpty()) }
    var date by rememberSaveable { mutableStateOf((record?.date ?: today).toString()) }
    var ongoing by rememberSaveable { mutableStateOf(record?.status != HealthStatus.RESOLVED) }
    var resolvedOn by rememberSaveable { mutableStateOf(record?.resolvedOn?.toString()) }
    var clinic by rememberSaveable { mutableStateOf(record?.clinic.orEmpty()) }
    var vet by rememberSaveable { mutableStateOf(record?.veterinarian.orEmpty()) }
    var nextDue by rememberSaveable { mutableStateOf(record?.nextDueOn?.toString()) }
    var endsOn by rememberSaveable { mutableStateOf(record?.endsOn?.toString()) }
    var notes by rememberSaveable { mutableStateOf(record?.notes.orEmpty()) }
    val startDate = LocalDate.parse(date)

    Dialog(onDismissRequest = { if (!isSaving) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(Modifier.fillMaxSize().background(colors.background).statusBarsPadding()
            .navigationBarsPadding().imePadding()) {
            Row(Modifier.fillMaxWidth().padding(start = 8.dp, end = 20.dp, top = 6.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onDismiss, enabled = !isSaving) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Text(if (record == null) "Add to health history" else "Edit ${type.label.lowercase()}",
                    style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
                verticalArrangement = FieldSpacing
            ) {
                if (record == null) {
                    PassportSectionLabel("What happened to ${pet.name}?")
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        HealthRecordType.entries.take(3).forEach { option ->
                            TypeChip(option, option == type) { type = option }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        HealthRecordType.entries.drop(3).forEach { option ->
                            TypeChip(option, option == type) { type = option }
                        }
                    }
                }
                OutlinedTextField(
                    value = title, onValueChange = { title = it.take(MAX_HEALTH_TITLE_LENGTH) },
                    modifier = Modifier.fillMaxWidth(), singleLine = true,
                    label = { Text(type.titleLabel()) }, placeholder = { Text(type.titleExample()) },
                    shape = RoundedCornerShape(16.dp)
                )
                PassportDateField(type.dateLabel(), startDate, "Choose a date", onPick = { date = it.toString() },
                    max = today)
                if (type.hasStatus) {
                    PassportSectionLabel(if (type == HealthRecordType.ILLNESS) "Status" else "Course")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = ongoing, onClick = { ongoing = true; resolvedOn = null },
                            label = { Text(if (type == HealthRecordType.ILLNESS) "Ongoing" else "Still taking") })
                        FilterChip(selected = !ongoing, onClick = { ongoing = false },
                            label = { Text(if (type == HealthRecordType.ILLNESS) "Recovered" else "Finished") })
                    }
                    if (!ongoing) {
                        PassportDateField(
                            if (type == HealthRecordType.ILLNESS) "Recovered on" else "Finished on",
                            resolvedOn?.let(LocalDate::parse), "Optional",
                            onPick = { resolvedOn = it.toString() }, min = startDate, max = today,
                            onClear = { resolvedOn = null }
                        )
                    }
                }
                if (type == HealthRecordType.MEDICATION) {
                    PassportDateField("Planned end date", endsOn?.let(LocalDate::parse), "Optional",
                        onPick = { endsOn = it.toString() }, min = startDate, onClear = { endsOn = null })
                }
                if (type == HealthRecordType.CHECKUP) {
                    PassportDateField("Next checkup", nextDue?.let(LocalDate::parse), "Optional",
                        onPick = { nextDue = it.toString() }, min = maxOf(startDate, today),
                        onClear = { nextDue = null })
                    PassportHint("A next checkup date shows in Home reminders and the Calendar.")
                }
                OutlinedTextField(value = clinic, onValueChange = { clinic = it.take(200) },
                    modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text("Clinic (optional)") },
                    shape = RoundedCornerShape(16.dp))
                OutlinedTextField(value = vet, onValueChange = { vet = it.take(200) },
                    modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text("Veterinarian (optional)") },
                    shape = RoundedCornerShape(16.dp))
                OutlinedTextField(value = notes, onValueChange = { notes = it.take(5000) },
                    modifier = Modifier.fillMaxWidth(), minLines = 3, maxLines = 8,
                    label = { Text(type.notesLabel()) }, shape = RoundedCornerShape(16.dp))
                if (type == HealthRecordType.MEDICATION) {
                    PassportHint("FurSight only records what your vet prescribed. It never suggests medicines or doses.")
                }
                if (record == null) PassportHint("You can add photos (lab results, prescriptions) after saving.")
                errorMessage?.let { Text(it, color = colors.error, style = MaterialTheme.typography.bodySmall) }
            }
            Surface(color = colors.surface, shadowElevation = 6.dp) {
                Button(
                    onClick = {
                        onSave(
                            HealthRecord(
                                id = record?.id ?: UUID.randomUUID().toString(), petId = pet.id, type = type,
                                title = title.trim(), date = startDate,
                                status = if (type.hasStatus) (if (ongoing) HealthStatus.ONGOING else HealthStatus.RESOLVED) else null,
                                resolvedOn = if (type.hasStatus && !ongoing) resolvedOn?.let(LocalDate::parse) else null,
                                clinic = clinic, veterinarian = vet,
                                nextDueOn = nextDue?.let(LocalDate::parse)?.takeIf { type == HealthRecordType.CHECKUP },
                                endsOn = endsOn?.let(LocalDate::parse)?.takeIf { type == HealthRecordType.MEDICATION },
                                notes = notes, attachments = record?.attachments.orEmpty()
                            )
                        )
                    },
                    enabled = title.isNotBlank() && !isSaving,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
                    shape = RoundedCornerShape(17.dp)
                ) { Text(if (isSaving) "Saving…" else if (record == null) "Save to history" else "Save changes") }
            }
        }
    }
}

@Composable
private fun TypeChip(type: HealthRecordType, selected: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = selected, onClick = onClick, label = { Text(type.label) },
        leadingIcon = { Icon(type.icon(), contentDescription = null, modifier = Modifier.padding(0.dp)) }
    )
}
