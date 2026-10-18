package com.thesis.fursight.feature.pets.presentation.components

import android.app.DatePickerDialog
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.automirrored.rounded.Notes
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.thesis.fursight.core.model.Pet
import com.thesis.fursight.feature.pets.domain.model.VaccinationRecord
import com.thesis.fursight.feature.pets.domain.model.PassportRecordType
import com.thesis.fursight.feature.pets.domain.model.VaccineOption
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID

private val DisplayDate = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.getDefault())

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun VaccinationRecordForm(
    pet: Pet,
    vaccine: VaccineOption?,
    availableVaccines: List<VaccineOption>,
    recordType: PassportRecordType,
    record: VaccinationRecord? = null,
    formSession: Int,
    initialNote: String,
    isSaving: Boolean,
    errorMessage: String?,
    onSave: (VaccinationRecord) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    val isDeworming = recordType == PassportRecordType.DEWORMING
    val isCustomVaccine = !isDeworming && record?.let { savedRecord ->
        availableVaccines.none { it.name == savedRecord.vaccineName }
    } == true
    val formKey = record?.id ?: vaccine?.name ?: recordType.name
    var dateGiven by rememberSaveable(pet.id, formKey, formSession) {
        mutableStateOf(record?.dateGiven?.toString() ?: LocalDate.now().toString())
    }
    var nextDue by rememberSaveable(pet.id, formKey, formSession) {
        mutableStateOf(record?.nextDueOn?.toString())
    }
    var provider by rememberSaveable(pet.id, formKey, formSession) {
        mutableStateOf(record?.providerName.orEmpty())
    }
    var notes by rememberSaveable(pet.id, formKey, formSession) {
        mutableStateOf(record?.notes ?: initialNote)
    }
    var vaccineName by rememberSaveable(pet.id, formKey, formSession) {
        mutableStateOf(
            record?.vaccineName?.takeIf { isDeworming && it != "Deworming" || isCustomVaccine }
                .orEmpty()
        )
    }
    var chosenVaccine by rememberSaveable(pet.id, formKey, formSession) {
        mutableStateOf(if (isCustomVaccine) "Other vaccine" else record?.vaccineName ?: vaccine?.name.orEmpty())
    }
    var vaccineMenuExpanded by rememberSaveable(pet.id, formKey, formSession) { mutableStateOf(false) }
    val resolvedName = when {
        isDeworming -> vaccineName.trim().ifBlank { "Deworming" }
        chosenVaccine == "Other vaccine" -> vaccineName.trim()
        else -> chosenVaccine
    }
    val given = runCatching { LocalDate.parse(dateGiven) }.getOrNull() ?: LocalDate.now()
    val due = nextDue?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
    val isDateValid = !given.isAfter(LocalDate.now()) && (due == null || !due.isBefore(given)) &&
        (isDeworming || resolvedName.isNotEmpty())

    fun pickDate(current: LocalDate, isDue: Boolean) {
        DatePickerDialog(
            context,
            { _, year, month, day ->
                val selected = LocalDate.of(year, month + 1, day)
                if (isDue) nextDue = selected.toString() else dateGiven = selected.toString()
            },
            current.year,
            current.monthValue - 1,
            current.dayOfMonth
        ).apply {
            if (isDue) datePicker.minDate = given.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
            else datePicker.maxDate = System.currentTimeMillis()
        }.show()
    }

    Column(Modifier.fillMaxSize().imePadding()) {
        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(17.dp)
        ) {
            Column(Modifier.fillMaxWidth().padding(top = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Box(Modifier.size(94.dp).clip(CircleShape)
                    .background(Brush.radialGradient(listOf(colors.primary.copy(alpha = 0.26f),
                        colors.primary.copy(alpha = 0.05f)))), contentAlignment = Alignment.Center) {
                    Icon(if (isDeworming) Icons.Rounded.LocalHospital else Icons.Rounded.Shield,
                        contentDescription = null,
                        modifier = Modifier.size(54.dp), tint = colors.primary)
                }
                Text(when {
                    record != null -> "Edit ${if (isDeworming) "deworming" else "vaccine"} record"
                    isDeworming -> "Deworming record"
                    else -> vaccine?.name ?: "Vaccine record"
                },
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold)
                Text(pet.name + " · " + if (isDeworming) "Keep treatment and due dates together"
                    else vaccine?.protectsAgainst ?: "Choose the vaccine listed on your vet record",
                    style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
            }

            if (!isDeworming && (vaccine == null || record != null)) {
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text("Vaccine", fontWeight = FontWeight.SemiBold)
                    ExposedDropdownMenuBox(
                        expanded = vaccineMenuExpanded,
                        onExpandedChange = { vaccineMenuExpanded = !vaccineMenuExpanded }
                    ) {
                        OutlinedTextField(
                            value = chosenVaccine,
                            onValueChange = {},
                            readOnly = true,
                            placeholder = { Text("Select vaccine") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = vaccineMenuExpanded) },
                            modifier = Modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp)
                        )
                        ExposedDropdownMenu(
                            expanded = vaccineMenuExpanded,
                            onDismissRequest = { vaccineMenuExpanded = false }
                        ) {
                            availableVaccines.forEach { option ->
                                DropdownMenuItem(
                                    text = { Column {
                                        Text(option.name, fontWeight = FontWeight.SemiBold)
                                        Text(option.protectsAgainst,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.onSurfaceVariant)
                                    } },
                                    onClick = {
                                        chosenVaccine = option.name
                                        vaccineName = if (option.name == "Other vaccine") "" else option.name
                                        vaccineMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }
            }

            if (isDeworming || chosenVaccine == "Other vaccine") {
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text(if (isDeworming) "Treatment or product · optional" else "Vaccine name on vet record",
                        fontWeight = FontWeight.SemiBold)
                    OutlinedTextField(
                        value = vaccineName,
                        onValueChange = { if (it.length <= 200) vaccineName = it },
                        placeholder = { Text(if (isDeworming) "As written on the vet record" else "Enter vaccine name") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text(if (isDeworming) "Date administered" else "Date given", fontWeight = FontWeight.SemiBold)
                DateField(value = given.format(DisplayDate), onClick = { pickDate(given, false) })
            }

            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text("Veterinarian or clinic", fontWeight = FontWeight.SemiBold)
                OutlinedTextField(
                    value = provider,
                    onValueChange = { if (it.length <= 200) provider = it },
                    placeholder = { Text("Optional") },
                    leadingIcon = { Icon(Icons.Rounded.LocalHospital, contentDescription = null) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp)
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text("Next date advised by vet", fontWeight = FontWeight.SemiBold)
                DateField(value = due?.format(DisplayDate) ?: "Select date",
                    onClick = { pickDate(due ?: given.plusYears(1), true) })
                if (due != null) {
                    Text(
                        "Clear date",
                        modifier = Modifier.align(Alignment.End).clickable { nextDue = null }
                            .padding(horizontal = 4.dp, vertical = 3.dp),
                        style = MaterialTheme.typography.labelMedium, color = colors.primary
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text("Notes", fontWeight = FontWeight.SemiBold)
                OutlinedTextField(
                    value = notes,
                    onValueChange = { if (it.length <= 5000) notes = it },
                    placeholder = { Text("Optional details") },
                    leadingIcon = { Icon(Icons.AutoMirrored.Rounded.Notes, contentDescription = null) },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(16.dp)
                )
            }

            Surface(shape = RoundedCornerShape(17.dp), color = colors.surfaceVariant.copy(alpha = 0.6f)) {
                Row(Modifier.padding(13.dp), horizontalArrangement = Arrangement.spacedBy(9.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Info, contentDescription = null,
                        tint = colors.primary, modifier = Modifier.size(18.dp))
                    Text("Set the next date from your vet's advice. FurSight won't guess a schedule.",
                        style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                }
            }
            if (!isDateValid) Text(
                if (!isDeworming && resolvedName.isBlank()) "Choose a vaccine before saving."
                else "Check the dates before saving.", color = colors.error)
            if (errorMessage != null) Text(errorMessage, color = colors.error)
            Spacer(Modifier.height(8.dp))
        }
        Surface(color = colors.surface, shadowElevation = 8.dp) {
            Button(
                onClick = {
                    onSave(VaccinationRecord(
                        id = record?.id ?: UUID.randomUUID().toString(),
                        petId = record?.petId ?: pet.id,
                        vaccineName = resolvedName,
                        dateGiven = given,
                        providerName = provider.trim().ifBlank { null },
                        nextDueOn = due,
                        notes = notes.trim(),
                        recordType = record?.recordType ?: recordType
                    ))
                },
                enabled = isDateValid && !isSaving,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp).height(54.dp),
                shape = RoundedCornerShape(17.dp),
                colors = ButtonDefaults.buttonColors(containerColor = colors.primary)
            ) {
                if (isSaving) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp,
                    color = colors.onPrimary)
                else Text(if (record == null) "Save record" else "Save changes", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun DateField(value: String, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outline)
    ) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = colors.primary)
            Text(value, modifier = Modifier.weight(1f),
                color = if (value == "Select date") colors.onSurfaceVariant else colors.onSurface)
        }
    }
}
