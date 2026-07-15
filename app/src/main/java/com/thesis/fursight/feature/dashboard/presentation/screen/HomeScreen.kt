package com.thesis.fursight.feature.dashboard.presentation.screen

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.thesis.fursight.core.model.LogEntry
import com.thesis.fursight.core.model.Pet
import com.thesis.fursight.core.model.Species
import com.thesis.fursight.core.ui.logging.EditLogDialog
import com.thesis.fursight.core.ui.logging.quicklog.QuickLogCategory
import com.thesis.fursight.core.ui.logging.quicklog.QuickLogDialog
import com.thesis.fursight.core.ui.logging.quicklog.VaccineLogAction
import com.thesis.fursight.feature.dashboard.presentation.components.FullScreenPetProfile
import com.thesis.fursight.feature.dashboard.presentation.components.HomeContent
import com.thesis.fursight.feature.dashboard.presentation.state.PetFilter
import com.thesis.fursight.feature.dashboard.presentation.state.PetViewMode
import com.thesis.fursight.feature.dashboard.presentation.state.ProfileQuickLogType
import com.thesis.fursight.feature.dashboard.presentation.state.buildRecommendationHeroState
import java.time.LocalDate
import com.thesis.fursight.core.model.LogType as DataLogType

@Composable
internal fun HomeScreen(
    pets: List<Pet>,
    logs: List<LogEntry>,
    onSelectPet: (String) -> Unit,
    onUpdatePet: (Pet) -> Unit,
    onAddLog: (String, LocalDate, DataLogType, String) -> Unit,
    onUpdateLog: (LogEntry) -> Unit,
    onDeleteLog: (String) -> Unit,
    onGoManage: () -> Unit,
    onOpenAi: () -> Unit,
    onFindVet: () -> Unit,
    onOpenCalendar: () -> Unit,
    viewMode: PetViewMode,
    onViewModeChange: (PetViewMode) -> Unit
) {
    var selectedFilter by remember { mutableStateOf(PetFilter.ALL) }
    var selectedPet by remember { mutableStateOf<Pet?>(null) }
    var quickLogPet by remember { mutableStateOf<Pet?>(null) }
    var quickLogCategory by remember { mutableStateOf<QuickLogCategory?>(null) }
    var editingLog by remember { mutableStateOf<LogEntry?>(null) }
    var permissionsAsked by remember { mutableStateOf(false) }

    val locationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {}

    val photosPermission =
        if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_IMAGES
        else Manifest.permission.READ_EXTERNAL_STORAGE

    val photosLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {}

    LaunchedEffect(Unit) {
        if (!permissionsAsked) {
            locationLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
            photosLauncher.launch(photosPermission)
            permissionsAsked = true
        }
    }

    val vaccinesDue = pets.count { !it.vaccinated }

    val attentionNeeded = remember(logs, pets) {
        val recentLogs = logs.filter { entry ->
            entry.date >= LocalDate.now().minusDays(7)
        }

        val flaggedLogsCount = recentLogs.count { entry ->
            when (entry.type) {
                DataLogType.APPETITE -> {
                    entry.note.contains("very poor", ignoreCase = true) ||
                            entry.note.contains("low", ignoreCase = true)
                }
                DataLogType.STOOL -> {
                    entry.note.contains("diarrhea", ignoreCase = true) ||
                            entry.note.contains("blood", ignoreCase = true) ||
                            entry.note.contains("mucus", ignoreCase = true) ||
                            entry.note.contains("loose", ignoreCase = true)
                }
                DataLogType.ENERGY -> {
                    entry.note.contains("fear", ignoreCase = true) ||
                            entry.note.contains("anxiety", ignoreCase = true) ||
                            entry.note.contains("anger", ignoreCase = true)
                }
                else -> false
            }
        }

        vaccinesDue + flaggedLogsCount
    }

    val recommendationState = remember(pets, logs) {
        buildRecommendationHeroState(pets, logs)
    }

    val filteredPets = remember(pets, selectedFilter) {
        when (selectedFilter) {
            PetFilter.ALL -> pets
            PetFilter.DOGS -> pets.filter { it.species == Species.DOG }
            PetFilter.CATS -> pets.filter { it.species == Species.CAT }
            PetFilter.VACCINATED -> pets.filter { it.vaccinated }
            PetFilter.NEEDS_VACCINE -> pets.filter { !it.vaccinated }
        }
    }

    HomeContent(
        pets = pets,
        filteredPets = filteredPets,
        recommendationState = recommendationState,
        attentionNeeded = attentionNeeded,
        vaccinesDue = vaccinesDue,
        selectedFilter = selectedFilter,
        viewMode = viewMode,
        onFilterSelected = {
            selectedFilter = it
        },
        onViewModeChange = onViewModeChange,
        onGoManage = onGoManage,
        onOpenAi = onOpenAi,
        onFindVet = onFindVet,
        onOpenCalendar = onOpenCalendar,
        onPetSelected = { pet ->
            onSelectPet(pet.id)
            selectedPet = pet
        }
    )

    selectedPet?.let { pet ->
        val latestPet = pets.find { it.id == pet.id } ?: pet
        FullScreenPetProfile(
            pet = latestPet,
            pets = pets,
            logs = logs,
            onClose = { selectedPet = null },
            onEditLog = { editingLog = it },
            onDeleteLog = { onDeleteLog(it.id) },
            onLogClick = { logType ->
                when (logType) {
                    ProfileQuickLogType.Appetite -> {
                        quickLogPet = pet
                        quickLogCategory = QuickLogCategory.APPETITE
                    }
                    ProfileQuickLogType.Energy -> {
                        quickLogPet = pet
                        quickLogCategory = QuickLogCategory.EMOTION
                    }
                    ProfileQuickLogType.Weight -> {
                        quickLogPet = pet
                        quickLogCategory = QuickLogCategory.WEIGHT
                    }
                    ProfileQuickLogType.VaccineDeworm -> {
                        quickLogPet = pet
                        quickLogCategory = QuickLogCategory.VACCINE
                    }
                    ProfileQuickLogType.Stool -> {
                        quickLogPet = pet
                        quickLogCategory = QuickLogCategory.STOOL
                    }
                }
            }
        )
    }

    quickLogPet?.let { pet ->
        val latestPet = pets.find { it.id == pet.id } ?: pet
        quickLogCategory?.let { category ->
            QuickLogDialog(
                pet = latestPet,
                category = category,
                onDismiss = {
                    quickLogPet = null
                    quickLogCategory = null
                },
                onSaveEmotion = { emotion, note ->
                    val speciesLabel = if (pet.species == Species.CAT) "cat" else "dog"
                    val emoji = if (pet.species == Species.CAT) emotion.catEmoji else emotion.dogEmoji
                    val finalNote = "$emoji ${emotion.label} ($speciesLabel)${if (note.isNotBlank()) " • $note" else ""}"

                    onAddLog(
                        pet.id,
                        LocalDate.now(),
                        DataLogType.ENERGY,
                        finalNote
                    )

                    quickLogPet = null
                    quickLogCategory = null
                },
                onSaveAppetite = { appetite, note ->
                    val finalNote = "${appetite.label} (${appetite.score}/5)${if (note.isNotBlank()) " • $note" else ""}"

                    onAddLog(
                        pet.id,
                        LocalDate.now(),
                        DataLogType.APPETITE,
                        finalNote
                    )

                    quickLogPet = null
                    quickLogCategory = null
                },
                onSaveWeight = { weightText, note ->
                    val weightValue = weightText.toDoubleOrNull()
                    if (weightValue != null) {
                        val finalNote = "$weightText kg${if (note.isNotBlank()) " • $note" else ""}"

                        onAddLog(
                            latestPet.id,
                            LocalDate.now(),
                            DataLogType.WEIGHT,
                            finalNote
                        )

                        onUpdatePet(latestPet.copy(weightKg = weightValue))
                    }

                    quickLogPet = null
                    quickLogCategory = null
                },
                onSaveStool = { stool, note ->
                    val finalNote = "${stool.label}${if (note.isNotBlank()) " • $note" else ""}"

                    onAddLog(
                        latestPet.id,
                        LocalDate.now(),
                        DataLogType.STOOL,
                        finalNote
                    )

                    quickLogPet = null
                    quickLogCategory = null
                },
                onSaveVaccine = { action, note ->
                    val finalNote = "${action.label} today${if (note.isNotBlank()) " • $note" else ""}"
                    val dataType = when (action) {
                        VaccineLogAction.VACCINATED -> DataLogType.VACCINE
                        VaccineLogAction.DEWORMED -> DataLogType.DEWORM
                    }

                    onAddLog(
                        latestPet.id,
                        LocalDate.now(),
                        dataType,
                        finalNote
                    )

                    if (action == VaccineLogAction.VACCINATED && !latestPet.vaccinated) {
                        onUpdatePet(latestPet.copy(vaccinated = true))
                    }

                    quickLogPet = null
                    quickLogCategory = null
                }
            )
        }
    }

    editingLog?.let { log ->
        EditLogDialog(
            log = log,
            onDismiss = { editingLog = null },
            onSave = { updatedNote ->
                onUpdateLog(log.copy(note = updatedNote))
                editingLog = null
            }
        )
    }
}