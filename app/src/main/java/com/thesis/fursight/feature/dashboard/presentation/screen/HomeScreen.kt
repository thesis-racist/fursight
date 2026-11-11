package com.thesis.fursight.feature.dashboard.presentation.screen

import androidx.compose.animation.Crossfade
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
import com.thesis.fursight.core.model.BreedWeightRange
import com.thesis.fursight.core.model.Species
import com.thesis.fursight.core.ui.logging.EditLogDialog
import com.thesis.fursight.core.ui.logging.quicklog.QuickLogCategory
import com.thesis.fursight.core.ui.logging.quicklog.PremiumQuickLogSheet
import com.thesis.fursight.core.ui.logging.quicklog.VaccineLogAction
import com.thesis.fursight.feature.dashboard.presentation.components.FullScreenPetProfile
import com.thesis.fursight.feature.dashboard.presentation.components.HomeContent
import com.thesis.fursight.feature.dashboard.presentation.components.HomeSkeleton
import com.thesis.fursight.feature.dashboard.presentation.viewmodel.HomeCareViewModel
import com.thesis.fursight.feature.dashboard.domain.model.CareFollowUpAction
import org.koin.androidx.compose.koinViewModel
import com.thesis.fursight.feature.dashboard.presentation.state.ProfileQuickLogType
import com.thesis.fursight.feature.dashboard.presentation.state.prioritizePetsForCare
import com.thesis.fursight.feature.dashboard.presentation.state.buildCareQuests
import com.thesis.fursight.feature.dashboard.presentation.state.CareQuest
import com.thesis.fursight.feature.dashboard.presentation.state.CareQuestKind
import com.thesis.fursight.feature.dashboard.presentation.state.WellnessWindow
import com.thesis.fursight.feature.dashboard.presentation.state.careStreak
import com.thesis.fursight.feature.dashboard.presentation.state.earnedBadges
import com.thesis.fursight.feature.dashboard.presentation.state.ownerCareScore
import com.thesis.fursight.feature.dashboard.presentation.components.moodState
import com.thesis.fursight.feature.dashboard.presentation.state.shouldShowHomeSkeleton
import java.time.LocalDate

@Composable
internal fun HomeScreen(
    pets: List<Pet>,
    logs: List<LogEntry>,
    weightRangeForPet: (Pet) -> BreedWeightRange? = { null },
    isPetsLoading: Boolean = false,
    isLogsLoading: Boolean = false,
    isLoadTimedOut: Boolean = false,
    onSelectPet: (String) -> Unit,
    onUpdatePet: (Pet) -> Unit,
    onAddLog: (LogDraft, () -> Unit) -> Unit,
    onUpdateLog: (LogEntry, () -> Unit) -> Unit,
    onDeleteLog: (String) -> Unit,
    onLogsRefresh: () -> Unit,
    onGoManage: () -> Unit,
    onOpenAi: (String?) -> Unit,
    onOpenVaccination: (Pet, String, String?, LogType) -> Unit,
    onViewAll: () -> Unit,
    openPetLogsId: String?,
    onOpenPetLogs: (String) -> Unit,
    onClosePetLogs: () -> Unit,
    today: LocalDate = LocalDate.now(),
    careVm: HomeCareViewModel = koinViewModel(),
    onOpenCalendar: (petId: String, date: LocalDate?) -> Unit = { _, _ -> }
) {
    val upcomingCare by careVm.items.collectAsState()
    val isCareLoading by careVm.isLoading.collectAsState()
    val hasCareError by careVm.hasError.collectAsState()
    val isSavingFollowUp by careVm.isSavingFollowUp.collectAsState()
    val followUpError by careVm.followUpError.collectAsState()
    LaunchedEffect(today) { careVm.refresh() }
    val selectedPet = pets.firstOrNull { it.id == openPetLogsId }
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
    val careCards = remember(pets, logs, upcomingCare, today, weightRangeForPet) {
        prioritizePetsForCare(pets, logs, today, upcomingCare, weightRangeForPet)
    }
    val ownerCare = remember(pets, logs, upcomingCare, today) {
        ownerCareScore(pets, WellnessWindow.WEEK, logs, upcomingCare, today)
    }
    val streak = remember(pets, logs, today) { careStreak(pets, logs, today) }
    val badges = remember(pets, ownerCare, streak, logs, upcomingCare, today) {
        earnedBadges(pets, ownerCare, streak, logs, upcomingCare, today)
    }
    // The mood face reads the same tone as the card colour and chip (one health source).
    val moodByPetId = remember(careCards) {
        careCards.mapNotNull { card -> card.health?.let { card.pet.id to it.moodState() } }.toMap()
    }
    val quests = remember(careCards, upcomingCare, today, logs, ownerCare) {
        buildCareQuests(
            careCards, upcomingCare, today, logs,
            ownerCare?.pets?.associate { it.petId to it.score }.orEmpty()
        )
    }

    fun openQuickLog(pet: Pet, category: QuickLogCategory, respondsToId: String? = null) {
        quickLogPet = pet
        quickLogRespondsToId = respondsToId
        quickLogCategory = category
    }

    fun reviewLog(pet: Pet, log: LogEntry) {
        if (log.type == LogType.VACCINE || log.type == LogType.DEWORM) {
            onSelectPet(pet.id)
            onOpenVaccination(pet, "", log.id, log.type)
        } else {
            when (log.type) {
                LogType.APPETITE -> QuickLogCategory.APPETITE
                LogType.ENERGY -> QuickLogCategory.EMOTION
                LogType.WEIGHT -> QuickLogCategory.WEIGHT
                LogType.STOOL -> QuickLogCategory.STOOL
                else -> null
            }?.let { openQuickLog(pet, it, log.id) }
        }
    }

    // Reminders only redirect: a care date opens the Calendar, everything else opens the pet's
    // profile, where the owner reviews and logs.
    fun handleQuest(quest: CareQuest) {
        val pet = pets.firstOrNull { it.id == quest.petId } ?: return
        if (quest.kind == CareQuestKind.CARE_DATE) {
            onOpenCalendar(pet.id, quest.dueOn)
        } else {
            onSelectPet(pet.id)
            onOpenPetLogs(pet.id)
        }
    }

    if (selectedPet == null) {
        val showSkeleton = shouldShowHomeSkeleton(
            isPetsLoading = isPetsLoading,
            isLogsLoading = isLogsLoading,
            isCareLoading = isCareLoading,
            hasPets = pets.isNotEmpty(),
            hasLogs = logs.isNotEmpty(),
            hasUpcomingCare = upcomingCare.isNotEmpty(),
            isProfileOpen = false,
            isLoadTimedOut = isLoadTimedOut,
        )
        Crossfade(targetState = showSkeleton, label = "Home skeleton") { loading ->
            if (loading) {
                HomeSkeleton()
            } else {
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
                        onOpenPetLogs(card.pet.id)
                    },
                    moodByPetId = moodByPetId,
                    ownerCare = ownerCare,
                    badges = badges,
                    onQuestAction = ::handleQuest
                )
            }
        }
    }

    selectedPet?.let { pet ->
        val latestPet =
            pets.find { it.id == pet.id } ?: pet

        FullScreenPetProfile(
            pet = latestPet,
            pets = pets,
            logs = logs,
            upcomingCare = upcomingCare,
            careCard = careCards.firstOrNull { it.pet.id == latestPet.id },
            weightRange = weightRangeForPet(latestPet),
            today = today,
            onOpenCareDates = {
                onClosePetLogs()
                savedMessage = null
                onOpenCalendar(latestPet.id, null)
            },
            savedMessage = savedMessage,
            isSavingFollowUp = isSavingFollowUp,
            followUpError = followUpError,
            onSavedMessageShown = { savedMessage = null },
            onClose = {
                onClosePetLogs()
                savedMessage = null
            },
            onAskAi = {
                onSelectPet(latestPet.id)
                onOpenAi(latestPet.id)
            },
            onOpenVaccinations = {
                onSelectPet(latestPet.id)
                onOpenVaccination(latestPet, "", null, LogType.VACCINE)
            },
            onEditLog = {
                editingLog = it
            },
            onReviewLog = { log -> reviewLog(latestPet, log) },
            onDeleteLog = {
                onDeleteLog(it.id)
            },
            onOpenFollowUp = careVm::clearFollowUpError,
            onSaveFollowUp = { update, onSaved ->
                careVm.recordFollowUp(update) {
                    onLogsRefresh()
                    savedMessage = if (update.action == CareFollowUpAction.COMPLETED)
                        "Care follow-up saved for ${latestPet.name}"
                    else "New care date saved for ${latestPet.name}"
                    onSaved()
                }
            },
            onLogClick = { logType ->
                if (logType == ProfileQuickLogType.VaccineDeworm) {
                    onSelectPet(latestPet.id)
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
            // Only surface a recommendation when reviewing the actual concern log for this pet.
            val reviewRecommendation = quickLogRespondsToId?.let { respondsId ->
                careCards.firstOrNull { it.pet.id == latestPet.id }
                    ?.takeIf { it.sourceLogId == respondsId }
                    ?.recommendation
            }
            PremiumQuickLogSheet(
                pet = latestPet,
                category = category,
                recommendation = reviewRecommendation,
                onAskAi = {
                    quickLogPet = null
                    quickLogCategory = null
                    quickLogRespondsToId = null
                    onOpenAi(latestPet.id)
                },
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
                    // The level lives in category_code; the note never carries a score, so
                    // the timeline cannot show a scale that disagrees with the Wellness Score.
                    val finalNote =
                        appetite.label +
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
