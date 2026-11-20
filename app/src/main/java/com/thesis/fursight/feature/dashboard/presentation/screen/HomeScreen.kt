package com.thesis.fursight.feature.dashboard.presentation.screen

import androidx.compose.animation.Crossfade
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.thesis.fursight.feature.dashboard.presentation.components.PetCardExtras
import com.thesis.fursight.feature.dashboard.presentation.state.petCardBrief
import com.thesis.fursight.feature.dashboard.presentation.state.todayChecks
import com.thesis.fursight.core.model.LogDraft
import com.thesis.fursight.core.model.LogEntry
import com.thesis.fursight.core.model.LogType
import com.thesis.fursight.core.model.Pet
import com.thesis.fursight.core.model.BreedWeightRange
import com.thesis.fursight.core.model.Species
import com.thesis.fursight.core.ui.logging.EditLogDialog
import com.thesis.fursight.core.ui.logging.quicklog.AppetiteLevel
import com.thesis.fursight.core.ui.logging.quicklog.DailyCheckSheet
import com.thesis.fursight.core.ui.logging.quicklog.DailyCheckStep
import com.thesis.fursight.core.ui.logging.quicklog.PetEmotion
import com.thesis.fursight.core.ui.logging.quicklog.QuickLogCategory
import com.thesis.fursight.core.ui.logging.quicklog.StoolLevel
import com.thesis.fursight.core.ui.logging.quicklog.PremiumQuickLogSheet
import com.thesis.fursight.core.ui.logging.quicklog.VaccineLogAction
import com.thesis.fursight.feature.dashboard.presentation.components.FullScreenPetProfile
import com.thesis.fursight.feature.dashboard.presentation.components.HomeContent
import com.thesis.fursight.feature.dashboard.presentation.components.HomeSkeleton
import com.thesis.fursight.feature.dashboard.presentation.viewmodel.HomeCareViewModel
import com.thesis.fursight.feature.dashboard.presentation.viewmodel.FuriInterventionViewModel
import com.thesis.fursight.feature.dashboard.domain.model.CareFollowUpAction
import com.thesis.fursight.feature.dashboard.domain.model.FuriIntervention
import com.thesis.fursight.feature.dashboard.domain.model.UpcomingCare
import org.koin.androidx.compose.koinViewModel
import com.thesis.fursight.feature.dashboard.presentation.state.ProfileQuickLogType
import com.thesis.fursight.feature.dashboard.presentation.state.prioritizePetsForCare
import com.thesis.fursight.feature.dashboard.presentation.state.buildCareQuests
import com.thesis.fursight.feature.dashboard.presentation.state.orderCardsByHealthState
import com.thesis.fursight.feature.dashboard.presentation.state.FuriAssessmentState
import com.thesis.fursight.feature.dashboard.presentation.state.CareQuest
import com.thesis.fursight.feature.dashboard.presentation.state.CareQuestKind
import com.thesis.fursight.feature.dashboard.presentation.state.WellnessWindow
import com.thesis.fursight.feature.dashboard.presentation.state.careStreak
import com.thesis.fursight.feature.dashboard.presentation.state.earnedBadges
import com.thesis.fursight.feature.dashboard.presentation.state.ownerCareScore
import com.thesis.fursight.feature.dashboard.presentation.state.shouldShowHomeSkeleton
import java.time.LocalDate

private data class DailyCheckTarget(val pet: Pet, val intervention: FuriIntervention? = null)

@Composable
internal fun HomeScreen(
    pets: List<Pet>,
    logs: List<LogEntry>,
    furiAssessments: Map<String, FuriAssessmentState>,
    interventionVm: FuriInterventionViewModel,
    onAssessPet: (String) -> Unit,
    weightRangeForPet: (Pet) -> BreedWeightRange? = { null },
    isPetsLoading: Boolean = false,
    isLogsLoading: Boolean = false,
    isLoadTimedOut: Boolean = false,
    onSelectPet: (String) -> Unit,
    onUpdatePet: (Pet) -> Unit,
    onAddLog: (LogDraft, () -> Unit) -> Unit,
    onAddLogs: (List<LogDraft>, (Int) -> Unit) -> Unit = { _, done -> done(0) },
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
    onOpenCalendar: (petId: String, date: LocalDate?) -> Unit = { _, _ -> },
    // Removing a care date belongs to the Calendar feature; the root scaffold wires it in.
    isRemovingCare: Boolean = false,
    removeCareError: String? = null,
    onClearRemoveCareError: () -> Unit = {},
    onRemoveScheduledCare: (UpcomingCare, () -> Unit) -> Unit = { _, _ -> }
) {
    val loadedCare by careVm.items.collectAsState()
    // A removed care date hides at once and is only removed on the server once the Undo
    // snackbar is gone, so Undo needs no restore.
    var pendingCareRemoval by remember { mutableStateOf<UpcomingCare?>(null) }
    val upcomingCare = remember(loadedCare, pendingCareRemoval) {
        loadedCare.filterNot { it.id == pendingCareRemoval?.id }
    }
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
    val interventionState by interventionVm.state.collectAsState()
    var dailyCheckTarget by remember { mutableStateOf<DailyCheckTarget?>(null) }
    var isSavingDailyCheck by remember { mutableStateOf(false) }
    var editingLog by remember {
        mutableStateOf<LogEntry?>(null)
    }
    var savedMessage by remember { mutableStateOf<String?>(null) }
    // If the server refuses a removal, the care date comes back and the owner is told.
    LaunchedEffect(removeCareError) {
        if (removeCareError != null && pendingCareRemoval != null) {
            pendingCareRemoval = null
            savedMessage = removeCareError
        }
    }
    val careCards = remember(pets, logs, upcomingCare, today, weightRangeForPet, furiAssessments) {
        prioritizePetsForCare(pets, logs, today, upcomingCare, weightRangeForPet).map { card ->
            val result = furiAssessments[card.pet.id] as? FuriAssessmentState.Ready
            card.copy(furiAssessment = result?.assessment)
        }
    }
    val ownerCare = remember(pets, logs, upcomingCare, today) {
        ownerCareScore(pets, WellnessWindow.WEEK, logs, upcomingCare, today)
    }
    val streak = remember(pets, logs, today) { careStreak(pets, logs, today) }
    val badges = remember(pets, ownerCare, streak, logs, upcomingCare, today) {
        earnedBadges(pets, ownerCare, streak, logs, upcomingCare, today)
    }
    val quests = remember(careCards, upcomingCare, today, logs, ownerCare) {
        buildCareQuests(
            careCards, upcomingCare, today, logs,
            ownerCare?.pets?.associate { it.petId to it.score }.orEmpty()
        )
    }
    val carouselCards = remember(careCards) { orderCardsByHealthState(careCards) }
    // The pet the carousel shows, kept across reorders, profile visits and reminder taps.
    var carouselPetId by rememberSaveable { mutableStateOf<String?>(null) }
    var scrollToCarouselRequest by remember { mutableIntStateOf(0) }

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

    // Reminders only redirect: a care date opens the Calendar, a logged concern scrolls up and
    // swipes the carousel to that pet's card (its state, colour and Review button are there),
    // and daily checks open the pet's profile, where the owner logs.
    fun handleQuest(quest: CareQuest) {
        val pet = pets.firstOrNull { it.id == quest.petId } ?: return
        if (quest.kind == CareQuestKind.CARE_DATE) {
            onOpenCalendar(pet.id, quest.dueOn)
        } else if (quest.kind == CareQuestKind.CONCERN && !quest.isFollowUpNudge) {
            carouselPetId = pet.id
            scrollToCarouselRequest++
        } else {
            onSelectPet(pet.id)
            onOpenPetLogs(pet.id)
        }
    }

    // The pet card's one short message and today's three checks. The whole card opens the
    // pet's profile, where reviewing and logging happen (owner decision, 2026-11-13).
    val todayChecksByPet = remember(pets, logs, today) {
        pets.associate { it.id to todayChecks(it.id, logs, today) }
    }
    val cardBriefs = remember(careCards, logs, today, todayChecksByPet) {
        careCards.associate { card ->
            card.pet.id to petCardBrief(card, logs, today,
                todayChecksByPet[card.pet.id] ?: todayChecks(card.pet.id, logs, today))
        }
    }
    val cardExtras = PetCardExtras(briefs = cardBriefs, checks = todayChecksByPet)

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
                    cards = carouselCards,
                    furiAssessments = furiAssessments,
                    quests = quests,
                    today = today,
                    isCareLoading = isCareLoading,
                    hasCareError = hasCareError,
                    onGoManage = onGoManage,
                    onOpenAi = { onOpenAi(null) },
                    onViewAll = onViewAll,
                    onPetSelected = { card ->
                        carouselPetId = card.pet.id
                        onSelectPet(card.pet.id)
                        onOpenPetLogs(card.pet.id)
                    },
                    ownerCare = ownerCare,
                    badges = badges,
                    onQuestAction = ::handleQuest,
                    focusedPetId = carouselPetId,
                    onFocusedPetChange = { carouselPetId = it },
                    scrollToCarouselRequest = scrollToCarouselRequest,
                    cardExtras = cardExtras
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
            assessmentState = furiAssessments[latestPet.id],
            onAssess = { onAssessPet(latestPet.id) },
            interventionState = interventionState.takeIf { it.petId == latestPet.id },
            onStartIntervention = interventionVm::start,
            onInterventionFollowUp = { intervention -> dailyCheckTarget = DailyCheckTarget(latestPet, intervention) },
            onCloseIntervention = interventionVm::close,
            onReloadIntervention = { interventionVm.load(latestPet.id) },
            weightRange = weightRangeForPet(latestPet),
            today = today,
            onOpenCareDates = {
                onClosePetLogs()
                savedMessage = null
                onOpenCalendar(latestPet.id, null)
            },
            savedMessage = savedMessage,
            isSavingFollowUp = isSavingFollowUp || isRemovingCare,
            followUpError = followUpError ?: removeCareError,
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
            onOpenFollowUp = {
                careVm.clearFollowUpError()
                onClearRemoveCareError()
            },
            onRemoveScheduledCare = { care, onRemoved ->
                // A second removal while one is waiting commits the first one now.
                pendingCareRemoval?.let { earlier -> onRemoveScheduledCare(earlier) {} }
                pendingCareRemoval = care
                onRemoved()
            },
            undoMessage = pendingCareRemoval?.let { "${it.title} removed from ${latestPet.name}'s schedule" },
            onUndo = { pendingCareRemoval = null },
            onUndoWindowEnded = {
                pendingCareRemoval?.let { care ->
                    onRemoveScheduledCare(care) { pendingCareRemoval = null }
                }
            },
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
                if (logType == ProfileQuickLogType.DailyCheck) {
                    dailyCheckTarget = DailyCheckTarget(latestPet)
                } else if (logType == ProfileQuickLogType.VaccineDeworm) {
                    onSelectPet(latestPet.id)
                    onOpenVaccination(latestPet, "", null, LogType.VACCINE)
                } else {
                    quickLogPet = latestPet
                    quickLogRespondsToId = null
                    quickLogCategory = when (logType) {
                        ProfileQuickLogType.DailyCheck -> null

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

    dailyCheckTarget?.let { target ->
        val latestPet = pets.find { it.id == target.pet.id } ?: target.pet
        val interventionId = target.intervention?.id
        val steps = remember(latestPet.id, logs, today, target) {
            val focusedStep = when (target.intervention?.plan?.trackedCheck) {
                LogType.APPETITE -> DailyCheckStep.APPETITE
                LogType.STOOL -> DailyCheckStep.STOOL
                LogType.ENERGY -> DailyCheckStep.ENERGY
                else -> null
            }
            if (focusedStep != null) return@remember listOf(focusedStep)
            val logged = logs.filter {
                it.petId == latestPet.id && it.date == today &&
                    (interventionId == null || it.furiInterventionId == interventionId)
            }.map { it.type }.toSet()
            buildList {
                if (LogType.APPETITE !in logged) add(DailyCheckStep.APPETITE)
                if (LogType.STOOL !in logged) add(DailyCheckStep.STOOL)
                if (LogType.ENERGY !in logged) add(DailyCheckStep.ENERGY)
            }.ifEmpty { DailyCheckStep.entries }
        }
        DailyCheckSheet(
            pet = latestPet,
            steps = steps,
            isSaving = isSavingDailyCheck,
            onDismiss = { if (!isSavingDailyCheck) dailyCheckTarget = null },
            onSave = { result ->
                val drafts = listOfNotNull(
                    result.appetite?.let { appetiteDraft(latestPet, it, "", null, today) },
                    result.stool?.let { stoolDraft(latestPet, it, "", null, today) },
                    result.emotion?.let { energyDraft(latestPet, it, "", null, today) }
                ).map { it.copy(furiInterventionId = interventionId) }
                isSavingDailyCheck = true
                onAddLogs(drafts) { saved ->
                    isSavingDailyCheck = false
                    // A failure keeps the sheet open (the error banner explains it), unless some
                    // checks were stored: then the sheet closes and a retry asks only the rest.
                    if (saved > 0) {
                        dailyCheckTarget = null
                        if (saved == drafts.size) {
                            savedMessage = if (interventionId != null) "Follow-up saved for ${latestPet.name}"
                                else "Daily check saved for ${latestPet.name}"
                        }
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
                    onAddLog(
                        energyDraft(latestPet, emotion, note, quickLogRespondsToId, LocalDate.now())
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
                    onAddLog(
                        appetiteDraft(latestPet, appetite, note, quickLogRespondsToId, LocalDate.now())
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
                    onAddLog(
                        stoolDraft(latestPet, stool, note, quickLogRespondsToId, LocalDate.now())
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

    val editablePet = editingLog?.let { log -> pets.find { it.id == log.petId } }
    val editCategory = when (editingLog?.type) {
        LogType.APPETITE -> QuickLogCategory.APPETITE
        LogType.STOOL -> QuickLogCategory.STOOL
        LogType.ENERGY -> QuickLogCategory.EMOTION
        LogType.WEIGHT -> QuickLogCategory.WEIGHT
        else -> null
    }
    // Daily checks and weight are edited in the same sheet used to log them, so the value
    // itself changes (and every score with it), not just the note.
    val editingValue = editingLog
    if (editingValue != null && editablePet != null && editCategory != null) {
        val log = editingValue
        val pet = editablePet
        fun saveEdit(draft: LogDraft, afterSave: () -> Unit = {}) {
            onUpdateLog(
                log.copy(categoryCode = draft.categoryCode, numericValue = draft.numericValue, note = draft.note)
            ) {
                editingLog = null
                savedMessage = "${log.type.displayLabel()} log updated"
                afterSave()
            }
        }
        PremiumQuickLogSheet(
            pet = pet,
            category = editCategory,
            editing = log,
            onDismiss = { editingLog = null },
            onSaveEmotion = { emotion, note -> saveEdit(energyDraft(pet, emotion, note, log.respondsToLogId, log.date)) },
            onSaveAppetite = { level, note -> saveEdit(appetiteDraft(pet, level, note, log.respondsToLogId, log.date)) },
            onSaveStool = { level, note -> saveEdit(stoolDraft(pet, level, note, log.respondsToLogId, log.date)) },
            onSaveWeight = { weightText, note ->
                val kg = weightText.toDoubleOrNull()
                if (kg != null && kg > 0.0) {
                    val draft = LogDraft(
                        petId = pet.id, date = log.date, type = LogType.WEIGHT, numericValue = kg,
                        unit = LogDraft.WEIGHT_UNIT, note = "$weightText kg" + noteSuffix(note),
                        respondsToLogId = log.respondsToLogId
                    )
                    // The profile weight follows the newest weigh-in only.
                    val isLatestWeighIn = logs.filter { it.petId == pet.id && it.type == LogType.WEIGHT }
                        .maxWithOrNull(compareBy<LogEntry> { it.date }.thenBy { it.createdAtMillis })?.id == log.id
                    saveEdit(draft) { if (isLatestWeighIn) onUpdatePet(pet.copy(weightKg = kg)) }
                }
            },
            onSaveVaccine = { _, _ -> editingLog = null }
        )
    }

    editingLog?.takeIf { editCategory == null }?.let { log ->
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

/*
 * One builder per daily check, shared by the single-check sheets and the Daily check, so both
 * paths store the same structured row (category_code is the value; the note never carries a score).
 */
internal fun appetiteDraft(pet: Pet, level: AppetiteLevel, note: String, respondsTo: String?, date: LocalDate) =
    LogDraft(
        petId = pet.id, date = date, type = LogType.APPETITE, categoryCode = level.name,
        numericValue = level.score.toDouble(), note = level.label + noteSuffix(note),
        respondsToLogId = respondsTo
    )

internal fun stoolDraft(pet: Pet, level: StoolLevel, note: String, respondsTo: String?, date: LocalDate) =
    LogDraft(
        petId = pet.id, date = date, type = LogType.STOOL, categoryCode = level.name,
        note = level.label + noteSuffix(note), respondsToLogId = respondsTo
    )

internal fun energyDraft(pet: Pet, emotion: PetEmotion, note: String, respondsTo: String?, date: LocalDate): LogDraft {
    val isCat = pet.species == Species.CAT
    val emoji = if (isCat) emotion.catEmoji else emotion.dogEmoji
    return LogDraft(
        petId = pet.id, date = date, type = LogType.ENERGY, categoryCode = emotion.name,
        note = "$emoji ${emotion.label} (${if (isCat) "cat" else "dog"})" + noteSuffix(note),
        respondsToLogId = respondsTo
    )
}

private fun LogType.displayLabel(): String = when (this) {
    LogType.ENERGY -> "Energy"
    else -> name.lowercase().replaceFirstChar { it.uppercase() }
}

private fun noteSuffix(note: String): String {
    return if (note.isBlank()) {
        ""
    } else {
        " • $note"
    }
}
