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
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.EventBusy
import androidx.compose.material.icons.rounded.EventRepeat
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.automirrored.rounded.Notes
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Vaccines
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.thesis.fursight.core.model.Pet
import com.thesis.fursight.feature.pets.domain.model.MAX_PRC_NUMBER_LENGTH
import com.thesis.fursight.feature.pets.domain.model.VaccinationRecord
import com.thesis.fursight.feature.pets.domain.model.PassportRecordType
import com.thesis.fursight.feature.pets.domain.model.ReproductiveStatus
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
    var expiry by rememberSaveable(pet.id, formKey, formSession) {
        mutableStateOf(record?.expiresOn?.toString())
    }
    var reproductiveStatus by rememberSaveable(pet.id, formKey, formSession) {
        mutableStateOf(record?.reproductiveStatus?.name)
    }
    var administeringVet by rememberSaveable(pet.id, formKey, formSession) {
        mutableStateOf(record?.administeringVeterinarian.orEmpty())
    }
    var prcNumber by rememberSaveable(pet.id, formKey, formSession) {
        mutableStateOf(record?.prcNumber.orEmpty())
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
    val expires = expiry?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
    val selectedStatus = ReproductiveStatus.entries.firstOrNull { it.name == reproductiveStatus }
    val isDateValid = !given.isAfter(LocalDate.now()) && (due == null || !due.isBefore(given)) &&
        (expires == null || !expires.isBefore(given)) && (isDeworming || resolvedName.isNotEmpty())

    fun pickDate(current: LocalDate, target: DateTarget) {
        DatePickerDialog(
            context,
            { _, year, month, day ->
                val selected = LocalDate.of(year, month + 1, day).toString()
                when (target) {
                    DateTarget.GIVEN -> dateGiven = selected
                    DateTarget.NEXT_DUE -> nextDue = selected
                    DateTarget.EXPIRY -> expiry = selected
                }
            },
            current.year,
            current.monthValue - 1,
            current.dayOfMonth
        ).apply {
            if (target == DateTarget.GIVEN) datePicker.maxDate = System.currentTimeMillis()
            else datePicker.minDate = given.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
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
                    FieldLabel(Icons.Rounded.Vaccines, "Vaccine")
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
                    FieldLabel(if (isDeworming) Icons.Rounded.LocalHospital else Icons.Rounded.Vaccines,
                        if (isDeworming) "Treatment or product · optional" else "Vaccine name on vet record")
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

            FormSectionHeader(Icons.Rounded.Event, "Dates")

            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                FieldLabel(Icons.Rounded.CalendarMonth,
                    if (isDeworming) "Date administered" else "Date given")
                DateField(value = given.format(DisplayDate), onClick = { pickDate(given, DateTarget.GIVEN) })
            }

            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                FieldLabel(Icons.Rounded.EventRepeat, "Next date advised by vet")
                DateField(value = due?.format(DisplayDate) ?: "Select date",
                    onClick = { pickDate(due ?: given.plusYears(1), DateTarget.NEXT_DUE) })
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
                FieldLabel(Icons.Rounded.EventBusy, "Expiry date · optional")
                DateField(value = expires?.format(DisplayDate) ?: "Select date",
                    onClick = { pickDate(expires ?: given.plusYears(1), DateTarget.EXPIRY) })
                if (expires != null) {
                    Text(
                        "Clear date",
                        modifier = Modifier.align(Alignment.End).clickable { expiry = null }
                            .padding(horizontal = 4.dp, vertical = 3.dp),
                        style = MaterialTheme.typography.labelMedium, color = colors.primary
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                FieldLabel(Icons.Rounded.HealthAndSafety, "Reproductive status · optional")
                Row(Modifier.fillMaxWidth().selectableGroup().testTag("reproductive_status_options"),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ReproductiveStatus.entries.forEach { option ->
                        val selected = option == selectedStatus
                        FilterChip(
                            selected = selected,
                            onClick = { reproductiveStatus = if (selected) null else option.name },
                            label = { Text(option.label) },
                            modifier = Modifier.weight(1f),
                            leadingIcon = if (selected) {
                                { Icon(Icons.Rounded.Check, contentDescription = null,
                                    modifier = Modifier.size(FilterChipDefaults.IconSize)) }
                            } else null,
                            shape = RoundedCornerShape(14.dp)
                        )
                    }
                }
                Text(if (selectedStatus == null) "Not set. Tap an option if your vet's record says so."
                    else "Tap again to clear.",
                    style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
            }

            FormSectionHeader(Icons.Rounded.MedicalServices, "Veterinarian")

            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                FieldLabel(Icons.Rounded.LocalHospital, "Clinic or hospital")
                OutlinedTextField(
                    value = provider,
                    onValueChange = { if (it.length <= 200) provider = it },
                    placeholder = { Text("Optional") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp)
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                FieldLabel(Icons.Rounded.Person, "Administering veterinarian")
                OutlinedTextField(
                    value = administeringVet,
                    onValueChange = { if (it.length <= 200) administeringVet = it },
                    placeholder = { Text("Optional · name as stamped on the card") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp)
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                FieldLabel(Icons.Rounded.Badge, "PRC No.")
                OutlinedTextField(
                    value = prcNumber,
                    onValueChange = { if (it.length <= MAX_PRC_NUMBER_LENGTH) prcNumber = it },
                    placeholder = { Text("Optional · license number") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp)
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                FieldLabel(Icons.AutoMirrored.Rounded.Notes, "Notes")
                OutlinedTextField(
                    value = notes,
                    onValueChange = { if (it.length <= 5000) notes = it },
                    placeholder = { Text("Optional details") },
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
                        recordType = record?.recordType ?: recordType,
                        reproductiveStatus = selectedStatus,
                        administeringVeterinarian = administeringVet.trim().ifBlank { null },
                        prcNumber = prcNumber.trim().ifBlank { null },
                        expiresOn = expires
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

private enum class DateTarget { GIVEN, NEXT_DUE, EXPIRY }

@Composable
private fun FormSectionHeader(icon: ImageVector, title: String) {
    val colors = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(icon, contentDescription = null, tint = colors.primary, modifier = Modifier.size(20.dp))
        Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold,
            color = colors.primary)
        HorizontalDivider(Modifier.weight(1f), color = colors.outlineVariant)
    }
}

@Composable
private fun FieldLabel(icon: ImageVector, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp))
        Text(text, fontWeight = FontWeight.SemiBold)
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
