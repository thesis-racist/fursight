package com.thesis.fursight.feature.dashboard.presentation.screen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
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
import com.thesis.fursight.core.ui.logging.quicklog.PremiumQuickLogSheet
import com.thesis.fursight.core.ui.logging.quicklog.VaccineLogAction
import com.thesis.fursight.feature.dashboard.presentation.components.FullScreenPetProfile
import com.thesis.fursight.feature.dashboard.presentation.components.HomeContent
import com.thesis.fursight.feature.dashboard.presentation.viewmodel.HomeCareViewModel
import org.koin.androidx.compose.koinViewModel
import com.thesis.fursight.feature.dashboard.presentation.state.ProfileQuickLogType
import com.thesis.fursight.feature.dashboard.presentation.state.prioritizePetsForCare
import com.thesis.fursight.feature.dashboard.presentation.state.buildCareQuests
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
    onOpenAi: (String?) -> Unit,
    onOpenVaccination: (Pet, String, String?, LogType) -> Unit,
    onViewAll: () -> Unit,
    initialPetId: String? = null,
    onInitialPetOpened: () -> Unit = {},
    today: LocalDate = LocalDate.now(),
    careVm: HomeCareViewModel = koinViewModel()
) {
    val upcomingCare by careVm.items.collectAsState()
    val isCareLoading by careVm.isLoading.collectAsState()
    val hasCareError by careVm.hasError.collectAsState()
    LaunchedEffect(today) { careVm.refresh() }
    var selectedPet by remember {
        mutableStateOf<Pet?>(null)
    }
    var quickLogPet by remember {
        mutableStateOf<Pet?>(null)
    }
    var quickLogCategory by remember {
        mutableStateOf<QuickLogCategory?>(null)
    }
    var quickLogRespondsToId by remember { mutableStateOf<String?>(null) }
    var editingLog by remember {
        mutableStateOf<LogEntry?>(null)
    }
    var savedMessage by remember { mutableStateOf<String?>(null) }
    val careCards = remember(pets, logs, upcomingCare, today) {
        prioritizePetsForCare(pets, logs, today, upcomingCare)
    }
    val quests = remember(careCards, upcomingCare, today) {
        buildCareQuests(careCards, upcomingCare, today)
    }

    LaunchedEffect(initialPetId, pets) {
        if (initialPetId != null) {
            selectedPet = pets.firstOrNull { it.id == initialPetId }
            onInitialPetOpened()
        }
    }

    HomeContent(
        cards = careCards,
        quests = quests,
        today = today,
        isCareLoading = isCareLoading,
        hasCareError = hasCareError,
        onGoManage = onGoManage,
        onOpenAi = { onOpenAi(null) },
        onViewAll = onViewAll,
        onPetSelected = { card ->
            onSelectPet(card.pet.id)
            selectedPet = card.pet
        }
    )

    selectedPet?.let { pet ->
        val latestPet =
            pets.find { it.id == pet.id } ?: pet

        FullScreenPetProfile(
            pet = latestPet,
            pets = pets,
            logs = logs,
            careCard = careCards.firstOrNull { it.pet.id == latestPet.id },
            today = today,
            savedMessage = savedMessage,
            onSavedMessageShown = { savedMessage = null },
            onClose = {
                selectedPet = null
                savedMessage = null
            },
            onAskAi = {
                onSelectPet(latestPet.id)
                selectedPet = null
                onOpenAi(latestPet.id)
            },
            onOpenVaccinations = {
                onSelectPet(latestPet.id)
                selectedPet = null
                onOpenVaccination(latestPet, "", null, LogType.VACCINE)
            },
            onEditLog = {
                editingLog = it
            },
            onReviewLog = { log ->
                if (log.type == LogType.VACCINE || log.type == LogType.DEWORM) {
                    onSelectPet(latestPet.id)
                    selectedPet = null
                    onOpenVaccination(latestPet, "", log.id, log.type)
                } else {
                    quickLogPet = latestPet
                    quickLogRespondsToId = log.id
                    quickLogCategory = when (log.type) {
                    LogType.APPETITE -> QuickLogCategory.APPETITE
                    LogType.ENERGY -> QuickLogCategory.EMOTION
                    LogType.WEIGHT -> QuickLogCategory.WEIGHT
                    LogType.STOOL -> QuickLogCategory.STOOL
                    LogType.NOTES -> null
                    LogType.VACCINE, LogType.DEWORM -> null
                    }
                }
            },
            onDeleteLog = {
                onDeleteLog(it.id)
            },
            onLogClick = { logType ->
                if (logType == ProfileQuickLogType.VaccineDeworm) {
                    onSelectPet(latestPet.id)
                    selectedPet = null
                    onOpenVaccination(latestPet, "", null, LogType.VACCINE)
                } else {
                    quickLogPet = latestPet
                    quickLogRespondsToId = null
                    quickLogCategory = when (logType) {
                        ProfileQuickLogType.Appetite ->
                            QuickLogCategory.APPETITE

                        ProfileQuickLogType.Energy ->
                            QuickLogCategory.EMOTION

                        ProfileQuickLogType.Weight ->
                            QuickLogCategory.WEIGHT

                        ProfileQuickLogType.VaccineDeworm ->
                            null

                        ProfileQuickLogType.Stool ->
                            QuickLogCategory.STOOL
                    }
                }
            }
        )
    }

    quickLogPet?.let { pet ->
        val latestPet =
            pets.find { it.id == pet.id } ?: pet

        quickLogCategory?.let { category ->
            PremiumQuickLogSheet(
                pet = latestPet,
                category = category,
                onDismiss = {
                    quickLogPet = null
                    quickLogCategory = null
                    quickLogRespondsToId = null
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
                            note = finalNote,
                            respondsToLogId = quickLogRespondsToId
                        )
                    ) {
                        quickLogPet = null
                        quickLogCategory = null
                        quickLogRespondsToId = null
                        savedMessage = "Energy update saved for ${latestPet.name}"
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
                            note = finalNote,
                            respondsToLogId = quickLogRespondsToId
                        )
                    ) {
                        quickLogPet = null
                        quickLogCategory = null
                        quickLogRespondsToId = null
                        savedMessage = "Appetite update saved for ${latestPet.name}"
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
                                    finalNote,
                                respondsToLogId = quickLogRespondsToId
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
                            quickLogRespondsToId = null
                            savedMessage = "Weight update saved for ${latestPet.name}"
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
                            note = finalNote,
                            respondsToLogId = quickLogRespondsToId
                        )
                    ) {
                        quickLogPet = null
                        quickLogCategory = null
                        quickLogRespondsToId = null
                        savedMessage = "Stool update saved for ${latestPet.name}"
                    }
                },
                onSaveVaccine = {
                        action,
                        note ->
                    quickLogPet = null
                    quickLogCategory = null
                    val careType = if (action == VaccineLogAction.DEWORMED) LogType.DEWORM else LogType.VACCINE
                    val followUpId = quickLogRespondsToId?.takeIf { id ->
                        logs.firstOrNull { it.id == id }?.type == careType
                    }
                    quickLogRespondsToId = null
                    onOpenVaccination(latestPet, note, followUpId, careType)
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
                    savedMessage = "Log updated"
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
