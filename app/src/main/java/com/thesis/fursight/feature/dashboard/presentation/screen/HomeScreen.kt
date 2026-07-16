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
import com.thesis.fursight.core.model.LogDraft
import com.thesis.fursight.core.model.LogEntry
import com.thesis.fursight.core.model.LogType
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

@Composable
internal fun HomeScreen(
    pets: List<Pet>,
    logs: List<LogEntry>,
    onSelectPet: (String) -> Unit,
    onUpdatePet: (Pet) -> Unit,
    onAddLog: (LogDraft, () -> Unit) -> Unit,
    onUpdateLog: (LogEntry, () -> Unit) -> Unit,
    onDeleteLog: (String) -> Unit,
    onGoManage: () -> Unit,
    onOpenAi: () -> Unit,
    onFindVet: () -> Unit,
    onOpenCalendar: () -> Unit,
    viewMode: PetViewMode,
    onViewModeChange: (PetViewMode) -> Unit
) {
    var selectedFilter by remember {
        mutableStateOf(PetFilter.ALL)
    }
    var selectedPet by remember {
        mutableStateOf<Pet?>(null)
    }
    var quickLogPet by remember {
        mutableStateOf<Pet?>(null)
    }
    var quickLogCategory by remember {
        mutableStateOf<QuickLogCategory?>(null)
    }
    var editingLog by remember {
        mutableStateOf<LogEntry?>(null)
    }
    var permissionsAsked by remember {
        mutableStateOf(false)
    }

    val locationLauncher =
        rememberLauncherForActivityResult(
            contract =
                ActivityResultContracts.RequestPermission()
        ) {}

    val photosPermission =
        if (Build.VERSION.SDK_INT >= 33) {
            Manifest.permission.READ_MEDIA_IMAGES
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }

    val photosLauncher =
        rememberLauncherForActivityResult(
            contract =
                ActivityResultContracts.RequestPermission()
        ) {}

    LaunchedEffect(Unit) {
        if (!permissionsAsked) {
            locationLauncher.launch(
                Manifest.permission.ACCESS_FINE_LOCATION
            )
            photosLauncher.launch(photosPermission)
            permissionsAsked = true
        }
    }

    val vaccinesDue =
        pets.count { pet -> !pet.vaccinated }

    val attentionNeeded =
        remember(logs, vaccinesDue) {
            val recentLogs =
                logs.filter { entry ->
                    entry.date >=
                        LocalDate.now().minusDays(7)
                }

            val flaggedLogsCount =
                recentLogs.count { entry ->
                    when (entry.type) {
                        LogType.APPETITE ->
                            entry.categoryCode in
                                setOf(
                                    "VERY_POOR",
                                    "LOW"
                                )

                        LogType.STOOL ->
                            entry.categoryCode in
                                setOf(
                                    "LOOSE",
                                    "DIARRHEA",
                                    "BLOOD_PRESENT",
                                    "MUCUS_PRESENT"
                                )

                        LogType.ENERGY ->
                            entry.categoryCode in
                                setOf(
                                    "FEAR",
                                    "ANXIETY",
                                    "ANGER"
                                )

                        else -> false
                    }
                }

            vaccinesDue + flaggedLogsCount
        }

    val recommendationState =
        remember(pets, logs) {
            buildRecommendationHeroState(
                pets,
                logs
            )
        }

    val filteredPets =
        remember(pets, selectedFilter) {
            when (selectedFilter) {
                PetFilter.ALL -> pets
                PetFilter.DOGS ->
                    pets.filter {
                        it.species == Species.DOG
                    }

                PetFilter.CATS ->
                    pets.filter {
                        it.species == Species.CAT
                    }

                PetFilter.VACCINATED ->
                    pets.filter { it.vaccinated }

                PetFilter.NEEDS_VACCINE ->
                    pets.filter { !it.vaccinated }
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
        val latestPet =
            pets.find { it.id == pet.id } ?: pet

        FullScreenPetProfile(
            pet = latestPet,
            pets = pets,
            logs = logs,
            onClose = {
                selectedPet = null
            },
            onEditLog = {
                editingLog = it
            },
            onDeleteLog = {
                onDeleteLog(it.id)
            },
            onLogClick = { logType ->
                quickLogPet = pet
                quickLogCategory =
                    when (logType) {
                        ProfileQuickLogType.Appetite ->
                            QuickLogCategory.APPETITE

                        ProfileQuickLogType.Energy ->
                            QuickLogCategory.EMOTION

                        ProfileQuickLogType.Weight ->
                            QuickLogCategory.WEIGHT

                        ProfileQuickLogType.VaccineDeworm ->
                            QuickLogCategory.VACCINE

                        ProfileQuickLogType.Stool ->
                            QuickLogCategory.STOOL
                    }
            }
        )
    }

    quickLogPet?.let { pet ->
        val latestPet =
            pets.find { it.id == pet.id } ?: pet

        quickLogCategory?.let { category ->
            QuickLogDialog(
                pet = latestPet,
                category = category,
                onDismiss = {
                    quickLogPet = null
                    quickLogCategory = null
                },
                onSaveEmotion = {
                        emotion,
                        note ->
                    val speciesLabel =
                        if (
                            latestPet.species ==
                                Species.CAT
                        ) {
                            "cat"
                        } else {
                            "dog"
                        }

                    val emoji =
                        if (
                            latestPet.species ==
                                Species.CAT
                        ) {
                            emotion.catEmoji
                        } else {
                            emotion.dogEmoji
                        }

                    val finalNote =
                        "$emoji ${emotion.label} " +
                            "($speciesLabel)" +
                            noteSuffix(note)

                    onAddLog(
                        LogDraft(
                            petId = latestPet.id,
                            date = LocalDate.now(),
                            type = LogType.ENERGY,
                            categoryCode =
                                emotion.name,
                            note = finalNote
                        )
                    ) {
                        quickLogPet = null
                        quickLogCategory = null
                    }
                },
                onSaveAppetite = {
                        appetite,
                        note ->
                    val finalNote =
                        "${appetite.label} " +
                            "(${appetite.score}/5)" +
                            noteSuffix(note)

                    onAddLog(
                        LogDraft(
                            petId = latestPet.id,
                            date = LocalDate.now(),
                            type = LogType.APPETITE,
                            categoryCode =
                                appetite.name,
                            numericValue =
                                appetite.score
                                    .toDouble(),
                            note = finalNote
                        )
                    ) {
                        quickLogPet = null
                        quickLogCategory = null
                    }
                },
                onSaveWeight = {
                        weightText,
                        note ->
                    val weightValue =
                        weightText.toDoubleOrNull()

                    if (weightValue != null) {
                        val finalNote =
                            "$weightText kg" +
                                noteSuffix(note)

                        onAddLog(
                            LogDraft(
                                petId =
                                    latestPet.id,
                                date =
                                    LocalDate.now(),
                                type =
                                    LogType.WEIGHT,
                                numericValue =
                                    weightValue,
                                unit =
                                    LogDraft.WEIGHT_UNIT,
                                note =
                                    finalNote
                            )
                        ) {
                            onUpdatePet(
                                latestPet.copy(
                                    weightKg =
                                        weightValue
                                )
                            )
                            quickLogPet = null
                            quickLogCategory = null
                        }
                    }
                },
                onSaveStool = {
                        stool,
                        note ->
                    val finalNote =
                        stool.label +
                            noteSuffix(note)

                    onAddLog(
                        LogDraft(
                            petId = latestPet.id,
                            date = LocalDate.now(),
                            type = LogType.STOOL,
                            categoryCode =
                                stool.name,
                            note = finalNote
                        )
                    ) {
                        quickLogPet = null
                        quickLogCategory = null
                    }
                },
                onSaveVaccine = {
                        action,
                        note ->
                    val finalNote =
                        "${action.label} today" +
                            noteSuffix(note)

                    val dataType =
                        when (action) {
                            VaccineLogAction.VACCINATED ->
                                LogType.VACCINE

                            VaccineLogAction.DEWORMED ->
                                LogType.DEWORM
                        }

                    onAddLog(
                        LogDraft(
                            petId = latestPet.id,
                            date = LocalDate.now(),
                            type = dataType,
                            note = finalNote
                        )
                    ) {
                        if (
                            action ==
                                VaccineLogAction
                                    .VACCINATED &&
                            !latestPet.vaccinated
                        ) {
                            onUpdatePet(
                                latestPet.copy(
                                    vaccinated = true
                                )
                            )
                        }

                        quickLogPet = null
                        quickLogCategory = null
                    }
                }
            )
        }
    }

    editingLog?.let { log ->
        EditLogDialog(
            log = log,
            onDismiss = {
                editingLog = null
            },
            onSave = { updatedNote ->
                onUpdateLog(
                    log.copy(
                        note = updatedNote
                    )
                ) {
                    editingLog = null
                }
            }
        )
    }
}

private fun noteSuffix(note: String): String {
    return if (note.isBlank()) {
        ""
    } else {
        " • $note"
    }
}
