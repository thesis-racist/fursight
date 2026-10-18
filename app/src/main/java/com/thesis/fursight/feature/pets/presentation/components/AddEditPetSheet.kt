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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ButtonDefaults.buttonColors
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import com.thesis.fursight.core.model.Pet
import com.thesis.fursight.core.model.Species
import com.thesis.fursight.core.ui.media.createCameraCapture
import com.thesis.fursight.core.util.PetWeightStatus
import com.thesis.fursight.core.util.assessPetWeight
import com.thesis.fursight.core.util.formatPetAge
import com.thesis.fursight.feature.pets.domain.model.BreedCatalog
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AddEditPetSheet(
    initialPet: Pet?,
    isSaving: Boolean,
    breedCatalog: BreedCatalog?,
    onDismiss: () -> Unit,
    onSave: (Pet, Uri?, String?) -> Unit,
    onOpenVaccinations: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current

    var species by rememberSaveable { mutableStateOf(initialPet?.species ?: Species.DOG) }
    var name by rememberSaveable { mutableStateOf(initialPet?.name ?: "") }
    var breed by rememberSaveable { mutableStateOf(initialPet?.breed ?: "") }
    var sex by rememberSaveable {
        mutableStateOf(initialPet?.sex?.takeIf { it == "Male" || it == "Female" } ?: "")
    }
    var weightText by rememberSaveable {
        mutableStateOf(initialPet?.weightKg?.let { formatWeight(it) } ?: "")
    }
    var imageUri by rememberSaveable { mutableStateOf(initialPet?.imageUri) }
    var birthDateMillis by rememberSaveable {
        mutableLongStateOf(initialPet?.birthDateMillis ?: 0L)
    }
    var showDatePicker by rememberSaveable { mutableStateOf(false) }
    var showPhotoSource by rememberSaveable { mutableStateOf(false) }
    var showLeaveForPassport by rememberSaveable { mutableStateOf(false) }
    var pendingCameraUri by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingCameraPath by rememberSaveable { mutableStateOf<String?>(null) }

    val breedOptions: List<String> = remember(species, breedCatalog) {
        val localBreeds = if (species == Species.DOG) DOG_BREEDS else CAT_BREEDS
        val apiBreeds = breedCatalog?.namesFor(species).orEmpty()
        (apiBreeds + localBreeds)
            .distinctBy { it.lowercase() }
            .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it })
    }

    val scrollState = rememberScrollState()

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            imageUri = uri.toString()
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { saved ->
        if (saved) {
            imageUri = pendingCameraUri
        } else {
            pendingCameraPath?.let { java.io.File(it).delete() }
        }
        pendingCameraUri = null
        pendingCameraPath = null
    }

    if (showPhotoSource) {
        AlertDialog(
            onDismissRequest = { showPhotoSource = false },
            title = { Text("Pet photo") },
            text = {
                Column {
                    TextButton(onClick = {
                        showPhotoSource = false
                        val capture = createCameraCapture(context)
                        pendingCameraUri = capture.uri.toString()
                        pendingCameraPath = capture.file.absolutePath
                        cameraLauncher.launch(capture.uri)
                    }) {
                        Icon(Icons.Rounded.CameraAlt, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Take photo")
                    }
                    TextButton(onClick = {
                        showPhotoSource = false
                        imagePickerLauncher.launch("image/*")
                    }) {
                        Icon(Icons.Rounded.PhotoLibrary, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Choose from gallery")
                    }
                }
            },
            confirmButton = {}
        )
    }

    val weightValue: Double? = weightText.toDoubleOrNull()
    val weightAssessment = remember(species, breed, birthDateMillis, weightValue, breedCatalog) {
        if (weightValue == null || !weightValue.isFinite() || weightValue <= 0) {
            null
        } else {
            assessPetWeight(
                pet = Pet(
                    id = initialPet?.id.orEmpty(),
                    species = species,
                    name = name,
                    breed = breed,
                    sex = sex,
                    birthDateMillis = birthDateMillis,
                    weightKg = weightValue
                ),
                expectedRange = breedCatalog?.weightRangeFor(species, breed),
                today = java.time.LocalDate.now()
            )
        }
    }
    val hasUnsavedChanges = initialPet?.let { pet ->
        species != pet.species || name != pet.name || breed != pet.breed ||
            sex != pet.sex || birthDateMillis != pet.birthDateMillis ||
            weightValue != pet.weightKg || imageUri != pet.imageUri
    } ?: false

    if (showLeaveForPassport) {
        AlertDialog(
            onDismissRequest = { showLeaveForPassport = false },
            title = { Text("Leave pet editor?") },
            text = { Text("Your unsaved profile changes will be lost.") },
            confirmButton = {
                TextButton(onClick = {
                    showLeaveForPassport = false
                    onOpenVaccinations()
                }) { Text("Continue") }
            },
            dismissButton = {
                TextButton(onClick = { showLeaveForPassport = false }) { Text("Stay") }
            }
        )
    }
    val ageLabel: String = if (birthDateMillis > 0L) formatPetAge(birthDateMillis) else ""
    val canSave: Boolean = name.trim().isNotEmpty() &&
            breed.trim().isNotEmpty() &&
            (sex == "Male" || sex == "Female") &&
            (weightText.isBlank() || (weightValue != null && weightValue.isFinite() && weightValue > 0)) &&
            birthDateMillis > 0L &&
            !isSaving

    if (showDatePicker) {
        LaunchedEffect(showDatePicker) {
            if (showDatePicker) {
                val calendar = Calendar.getInstance().apply {
                    if (birthDateMillis > 0L) {
                        timeInMillis = birthDateMillis
                    } else {
                        timeInMillis = defaultBirthDateMillis()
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
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onDismiss, enabled = !isSaving) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = if (initialPet == null) "Add pet" else "Edit pet",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = colors.onSurface
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier.padding(top = 12.dp, bottom = 8.dp),
                contentAlignment = Alignment.BottomEnd
            ) {
                Surface(
                    modifier = Modifier
                        .size(116.dp)
                        .clip(CircleShape)
                        .clickable { showPhotoSource = true },
                    shape = CircleShape,
                    color = colors.surfaceVariant,
                    border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.55f))
                ) {
                    if (imageUri.isNullOrBlank()) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.CameraAlt, contentDescription = "Add pet photo", tint = colors.onSurfaceVariant)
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
                Surface(
                    modifier = Modifier.size(38.dp).clickable { showPhotoSource = true },
                    shape = CircleShape,
                    color = colors.primary
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.CameraAlt, contentDescription = "Change pet photo", tint = colors.onPrimary, modifier = Modifier.size(20.dp))
                    }
                }
            }
            if (!imageUri.isNullOrBlank()) {
                TextButton(onClick = { imageUri = null }) { Text("Remove photo") }
            }

        Spacer(modifier = Modifier.height(14.dp))

        FormSection(title = "Pet type") {
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier.fillMaxWidth()
            ) {
                SegmentedButton(
                    selected = species == Species.DOG,
                    onClick = {
                        if (species != Species.DOG) {
                            species = Species.DOG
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
                        if (species != Species.CAT) {
                            species = Species.CAT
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

        FormSection(title = "Details") {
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

        FormSection(title = "Health") {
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
                    label = "Weight (kg) · optional",
                    keyboardType = KeyboardType.Decimal,
                    isError = weightText.isNotBlank() && (weightValue == null || !weightValue.isFinite() || weightValue <= 0),
                    supportingText = when {
                        weightText.isNotBlank() && (weightValue == null || !weightValue.isFinite() || weightValue <= 0) ->
                            "Enter a weight above zero"
                        else -> when (weightAssessment?.status) {
                            PetWeightStatus.BELOW_EXPECTED_RANGE -> "Below the typical adult range for this breed and age"
                            PetWeightStatus.WITHIN_EXPECTED_RANGE -> "Within the typical adult range for this breed and age"
                            PetWeightStatus.ABOVE_EXPECTED_RANGE -> "Above the typical range; consider a veterinary check"
                            PetWeightStatus.GROWING -> "Still growing; adult breed range is not applied"
                            PetWeightStatus.NO_REFERENCE -> "No breed range available; only extreme weights can be flagged"
                            null -> null
                        }
                    }
                )

                VaccinationRow(
                    isAvailable = initialPet != null,
                    onClick = {
                        if (hasUnsavedChanges) showLeaveForPassport = true
                        else onOpenVaccinations()
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = colors.surface,
            shadowElevation = 8.dp
        ) {
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp)) {
            Button(
                onClick = {
                    val petToSave: Pet = initialPet?.copy(
                        species = species,
                        name = name.trim(),
                        breed = breed.trim(),
                        sex = sex,
                        birthDateMillis = birthDateMillis,
                        weightKg = weightValue,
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
                            imageUri = imageUri
                        )

                    val newImageUri = imageUri?.let { uriString ->

                        if (uriString.startsWith("http")) null
                        else Uri.parse(uriString)
                    }
                    val oldImageUrl = initialPet?.imageUri?.takeIf { it.startsWith("http") }
                    onSave(petToSave, newImageUri, oldImageUrl)
                },
                enabled = canSave,
                modifier = Modifier.fillMaxWidth().height(54.dp),
                shape = RoundedCornerShape(16.dp),
                colors = buttonColors(
                    containerColor = colors.primary,
                    contentColor = colors.onPrimary
                )
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = colors.onPrimary
                    )
                } else {
                    Text(if (initialPet == null) "Save pet" else "Save changes")
                }
            }
        }
        }
    }
}
