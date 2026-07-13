package com.thesis.fursight.feature.pets.presentation.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults.buttonColors
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.thesis.fursight.feature.dashboard.presentation.screen.formatPetAge
import com.thesis.fursight.feature.pets.domain.model.Pet
import com.thesis.fursight.feature.pets.domain.model.Species
import com.thesis.fursight.feature.pets.presentation.screen.CAT_BREEDS
import com.thesis.fursight.feature.pets.presentation.screen.DOG_BREEDS
import com.thesis.fursight.feature.pets.presentation.screen.defaultBirthDateMillis
import com.thesis.fursight.feature.pets.presentation.screen.formatWeight
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AddEditPetSheet(
    initialPet: Pet?,
    onDismiss: () -> Unit,
    onSave: (Pet, Uri?, String?) -> Unit,
) {
    val colors = MaterialTheme.colorScheme

    var species by rememberSaveable { mutableStateOf(initialPet?.species ?: Species.DOG) }
    var name by rememberSaveable { mutableStateOf(initialPet?.name ?: "") }
    var breed by rememberSaveable { mutableStateOf(initialPet?.breed ?: "") }
    var sex by rememberSaveable { mutableStateOf(initialPet?.sex ?: "Unknown") }
    var weightText by rememberSaveable {
        mutableStateOf(initialPet?.weightKg?.let { formatWeight(it) } ?: "")
    }
    var vaccinated by rememberSaveable { mutableStateOf(initialPet?.vaccinated ?: false) }
    var imageUri by rememberSaveable { mutableStateOf(initialPet?.imageUri) }
    var birthDateMillis by rememberSaveable {
        mutableLongStateOf(initialPet?.birthDateMillis ?: defaultBirthDateMillis())
    }
    var showDatePicker by rememberSaveable { mutableStateOf(false) }

    val breedOptions: List<String> = remember(species) {
        if (species == Species.DOG) DOG_BREEDS else CAT_BREEDS
    }

    val scrollState = rememberScrollState()

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            imageUri = uri.toString()
        }
    }

    val weightValue: Double? = weightText.toDoubleOrNull()
    val ageLabel: String = formatPetAge(birthDateMillis)
    val canSave: Boolean = name.trim().isNotEmpty() &&
            breed.trim().isNotEmpty() &&
            weightValue != null &&
            birthDateMillis > 0L

    if (showDatePicker) {
        val context = LocalContext.current

        LaunchedEffect(showDatePicker) {
            if (showDatePicker) {
                val calendar = Calendar.getInstance().apply {
                    if (birthDateMillis > 0L) {
                        birthDateMillis
                    } else {
                        System.currentTimeMillis()
                    }
                }

                val year = calendar.get(Calendar.YEAR)
                val month = calendar.get(Calendar.MONTH)
                val day = calendar.get(Calendar.DAY_OF_MONTH)

                val dialog = android.app.DatePickerDialog(
                    context,
                    { _, selectedYear, selectedMonth, selectedDayOfMonth ->
                        val selectedCalendar = Calendar.getInstance().apply {
                            set(Calendar.YEAR, selectedYear)
                            set(Calendar.MONTH, selectedMonth)
                            set(Calendar.DAY_OF_MONTH, selectedDayOfMonth)
                            set(Calendar.HOUR_OF_DAY, 0)
                            set(Calendar.MINUTE, 0)
                            set(Calendar.SECOND, 0)
                            set(Calendar.MILLISECOND, 0)
                        }

                        val selectedDateMillis = selectedCalendar.timeInMillis
                        val todayMillis = System.currentTimeMillis()

                        if (selectedDateMillis <= todayMillis) {
                            birthDateMillis = selectedDateMillis
                        }

                        showDatePicker = false
                    },
                    year,
                    month,
                    day
                )

                dialog.datePicker.maxDate = System.currentTimeMillis()

                dialog.setOnDismissListener {
                    showDatePicker = false
                }

                dialog.show()
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(scrollState)
            .imePadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        SheetTopHeader(
            title = if (initialPet == null) "Add Pet" else "Edit Pet",
            subtitle = "Set up your pet profile with cleaner and more complete information."
        )

        Spacer(modifier = Modifier.height(18.dp))

        FormSection(title = "Photo") {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    modifier = Modifier
                        .size(92.dp)
                        .clip(CircleShape)
                        .clickable { imagePickerLauncher.launch("image/*") },
                    shape = CircleShape,
                    color = colors.surfaceVariant,
                    border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.55f))
                ) {
                    if (imageUri.isNullOrBlank()) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.CameraAlt,
                                contentDescription = "Pick photo",
                                tint = colors.onSurfaceVariant
                            )
                        }
                    } else {
                        AsyncImage(
                            model = imageUri,
                            contentDescription = "Pet photo",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    }
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Pet photo",
                        color = colors.onSurface,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Add a clear photo for faster recognition and a better-looking profile.",
                        color = colors.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall
                    )

                    if (!imageUri.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        TextButton(
                            onClick = { imageUri = null }
                        ) {
                            Text("Remove photo")
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        FormSection(title = "Pet Type") {
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier.fillMaxWidth()
            ) {
                SegmentedButton(
                    selected = species == Species.DOG,
                    onClick = {
                        species = Species.DOG
                        if (breed !in DOG_BREEDS) {
                            breed = ""
                        }
                    },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
                ) {
                    Text("Dog")
                }

                SegmentedButton(
                    selected = species == Species.CAT,
                    onClick = {
                        species = Species.CAT
                        if (breed !in CAT_BREEDS) {
                            breed = ""
                        }
                    },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
                ) {
                    Text("Cat")
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        FormSection(title = "Basic Information") {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StyledField(
                    value = name,
                    onValueChange = { name = it },
                    label = "Name"
                )

                BreedAutocomplete(
                    label = "Breed",
                    value = breed,
                    options = breedOptions,
                    onValueChange = { breed = it }
                )

                SexDropdown(
                    value = sex,
                    onValueChange = { sex = it }
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        FormSection(title = "Health Details") {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                BirthDatePickerCard(
                    birthDateMillis = birthDateMillis,
                    ageLabel = ageLabel,
                    onClick = {
                        showDatePicker = true
                    }
                )

                StyledField(
                    value = weightText,
                    onValueChange = { weightText = it },
                    label = "Weight (kg)",
                    keyboardType = KeyboardType.Decimal,
                    isError = weightText.isNotBlank() && weightValue == null,
                    supportingText = if (weightText.isNotBlank() && weightValue == null) {
                        "Enter a valid number like 3.5"
                    } else {
                        null
                    }
                )

                VaccinationRow(
                    checked = vaccinated,
                    onCheckedChange = { vaccinated = it }
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.weight(1f)
            ) {
                Text("Cancel")
            }

            Button(
                onClick = {
                    val petToSave: Pet = initialPet?.copy(
                        species = species,
                        name = name.trim(),
                        breed = breed.trim(),
                        sex = sex,
                        birthDateMillis = birthDateMillis,
                        weightKg = weightValue,
                        vaccinated = vaccinated,
                        imageUri = imageUri
                    )
                        ?: Pet(
                            id = java.util.UUID.randomUUID().toString(),
                            species = species,
                            name = name.trim(),
                            breed = breed.trim(),
                            sex = sex,
                            birthDateMillis = birthDateMillis,
                            weightKg = weightValue,
                            vaccinated = vaccinated,
                            imageUri = imageUri
                        )
                    // Parse imageUri to Uri if it's a local file, null if remote URL
                    val newImageUri = imageUri?.let { uriString ->
                        // If it's already a remote URL (starts with http), don't pass as new image
                        if (uriString.startsWith("http")) null
                        else Uri.parse(uriString)
                    }
                    val oldImageUrl = initialPet?.imageUri?.takeIf { it.startsWith("http") }
                    onSave(petToSave, newImageUri, oldImageUrl)
                },
                enabled = canSave,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(16.dp),
                colors = buttonColors(
                    containerColor = colors.primary,
                    contentColor = colors.onPrimary
                )
            ) {
                Text("Save Pet")
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}