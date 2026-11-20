package com.thesis.fursight.feature.dashboard.presentation.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.thesis.fursight.core.model.LogEntry
import com.thesis.fursight.core.model.LogType
import com.thesis.fursight.core.model.Pet
import com.thesis.fursight.core.model.BreedWeightRange
import com.thesis.fursight.core.util.PetWeightStatus
import com.thesis.fursight.feature.dashboard.presentation.state.WellnessFactor
import com.thesis.fursight.feature.dashboard.presentation.state.WellnessWindow
import com.thesis.fursight.feature.dashboard.presentation.state.DAILY_CHECK_COUNT
import com.thesis.fursight.feature.dashboard.presentation.state.dailyChecksLogged
import com.thesis.fursight.feature.dashboard.presentation.state.petCareScore
import com.thesis.fursight.feature.dashboard.presentation.state.wellnessSummary
import com.thesis.fursight.feature.dashboard.domain.model.CareFollowUpUpdate
import com.thesis.fursight.feature.dashboard.domain.model.FuriIntervention
import com.thesis.fursight.feature.dashboard.domain.model.FuriInterventionPlan
import com.thesis.fursight.feature.dashboard.domain.model.InterventionResolution
import com.thesis.fursight.feature.dashboard.domain.model.UpcomingCare
import com.thesis.fursight.feature.dashboard.presentation.state.PetCareCardState
import com.thesis.fursight.feature.dashboard.presentation.state.FuriAssessmentState
import com.thesis.fursight.feature.dashboard.presentation.state.interventionPlan
import com.thesis.fursight.feature.dashboard.presentation.state.interventionProgress
import com.thesis.fursight.feature.dashboard.presentation.state.shouldLogPlanFollowUp
import com.thesis.fursight.feature.dashboard.presentation.viewmodel.InterventionUiState
import com.thesis.fursight.feature.dashboard.presentation.state.PetLogDateWindow
import com.thesis.fursight.feature.dashboard.presentation.state.PetLogSection
import com.thesis.fursight.feature.dashboard.presentation.state.ProfileQuickLogType
import com.thesis.fursight.feature.dashboard.presentation.state.SHOW_SCORE_CARDS
import com.thesis.fursight.feature.dashboard.presentation.state.filterPetLogs
import com.thesis.fursight.feature.dashboard.presentation.state.historyPage
import com.thesis.fursight.feature.dashboard.presentation.state.logMonths
import com.thesis.fursight.feature.dashboard.presentation.state.prioritizePetsForCare
import com.thesis.fursight.feature.dashboard.presentation.state.HISTORY_PAGE_SIZE
import com.thesis.fursight.feature.dashboard.presentation.state.INITIAL_HISTORY_COUNT
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.launch

@Composable
internal fun FullScreenPetProfile(
    pet: Pet,
    pets: List<Pet>,
    logs: List<LogEntry>,
    upcomingCare: List<UpcomingCare>,
    careCard: PetCareCardState?,
    today: LocalDate,
    savedMessage: String?,
    isSavingFollowUp: Boolean,
    followUpError: String?,
    onSavedMessageShown: () -> Unit,
    onClose: () -> Unit,
    onAskAi: () -> Unit,
    onOpenVaccinations: () -> Unit,
    onEditLog: (LogEntry) -> Unit,
    onReviewLog: (LogEntry) -> Unit,
    onLogClick: (ProfileQuickLogType) -> Unit,
    onOpenFollowUp: () -> Unit,
    onSaveFollowUp: (CareFollowUpUpdate, () -> Unit) -> Unit,
    onDeleteLog: (LogEntry) -> Unit,
    /** Takes a scheduled care item off the schedule after the owner confirms. */
    onRemoveScheduledCare: (UpcomingCare, () -> Unit) -> Unit = { _, _ -> },
    /** Shown with an Undo action after a removal; the removal is committed when it closes. */
    undoMessage: String? = null,
    onUndo: () -> Unit = {},
    onUndoWindowEnded: () -> Unit = {},
    weightRange: BreedWeightRange? = null,
    onOpenCareDates: () -> Unit = {},
    assessmentState: FuriAssessmentState? = null,
    onAssess: (() -> Unit)? = null,
    interventionState: InterventionUiState? = null,
    onStartIntervention: (FuriInterventionPlan) -> Unit = {},
    onInterventionFollowUp: (FuriIntervention) -> Unit = {},
    onCloseIntervention: (InterventionResolution) -> Unit = {},
    onReloadIntervention: () -> Unit = {}
) {
    val colors = MaterialTheme.colorScheme
    val currentPet = remember(pets, pet.id) {
        pets.find { it.id == pet.id } ?: pet
    }
    val petLogs = remember(logs, currentPet.id) {
        logs.filter { it.petId == currentPet.id }
    }
    val scheduledCare = remember(upcomingCare, currentPet.id) {
        upcomingCare.filter { it.petId == currentPet.id &&
            (it.recordType == "OTHER" || it.recordType == "VET_VISIT") }
    }
    val followUpsBySourceId = remember(petLogs) {
        buildMap<String, LogEntry> {
            petLogs.forEach { log ->
                log.respondsToLogId?.let { sourceId ->
                    val previous = get(sourceId)
                    if (previous == null || log.createdAtMillis > previous.createdAtMillis) {
                        put(sourceId, log)
                    }
                }
            }
        }
    }
    val currentCare = careCard ?: remember(currentPet, petLogs, today) {
        prioritizePetsForCare(listOf(currentPet), petLogs, today).first()
    }
    var section by rememberSaveable(currentPet.id) { mutableStateOf(PetLogSection.ALL) }
    var query by rememberSaveable(currentPet.id) { mutableStateOf("") }
    var dateWindow by rememberSaveable(currentPet.id) { mutableStateOf(PetLogDateWindow.ANY) }
    var type by rememberSaveable(currentPet.id) { mutableStateOf<LogType?>(null) }
    var selectedMonthText by rememberSaveable(currentPet.id) { mutableStateOf<String?>(null) }
    var visibleHistoryCount by rememberSaveable(currentPet.id) { mutableStateOf(INITIAL_HISTORY_COUNT) }
    var previousHistoryFilter by remember(currentPet.id) { mutableStateOf<List<Any?>?>(null) }
    var showHistoryFilters by remember { mutableStateOf(false) }
    var linkedUpdate by remember { mutableStateOf<LogEntry?>(null) }
    var showLogSheet by rememberSaveable(currentPet.id) { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<LogEntry?>(null) }
    var selectedCare by remember { mutableStateOf<UpcomingCare?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    // The back button and trophy float over the list, so a scroll must stop below them,
    // otherwise the filter bar and the first log end up hidden underneath.
    val density = LocalDensity.current
    val belowTopBarOffset = -(WindowInsets.statusBars.getTop(density) +
        with(density) { PROFILE_TOP_BAR_HEIGHT.roundToPx() })
    val showFindShortcut by remember { derivedStateOf { listState.firstVisibleItemIndex > FILTERS_ITEM_INDEX - 1 } }
    // Solid as soon as the photo left on screen is shorter than the bar itself; waiting for
    // the whole photo to scroll away let the buttons float over the status card below it.
    val topBarHeightPx = -belowTopBarOffset
    val heroScrolledAway by remember {
        derivedStateOf {
            val hero = listState.layoutInfo.visibleItemsInfo.firstOrNull()
            listState.firstVisibleItemIndex > 0 ||
                (hero != null && hero.size - listState.firstVisibleItemScrollOffset < topBarHeightPx)
        }
    }
    val visibleLogs = remember(petLogs, section, query, dateWindow, type, today) {
        filterPetLogs(petLogs, section, query, dateWindow, type, today)
    }
    val selectedMonth = selectedMonthText?.let(YearMonth::parse)
    val monthOptions = remember(petLogs) { logMonths(petLogs) }
    val history = remember(visibleLogs, selectedMonth, visibleHistoryCount) {
        historyPage(visibleLogs, selectedMonth, visibleHistoryCount)
    }
    val timelineRows = remember(history.logs) {
        buildList {
            history.logs.groupBy { it.date }.forEach { (date, dateLogs) ->
                add(PetTimelineRow.DateHeading(date))
                dateLogs.forEach { add(PetTimelineRow.Entry(it)) }
            }
        }
    }
    val sourceLog = petLogs.firstOrNull { it.id == currentCare.sourceLogId }
    val suggestedType = sourceLog?.type
    // Open on Today only once something was logged today; otherwise the card would greet the
    // owner with an empty "--" even when yesterday showed a concern.
    var wellnessWindowName by rememberSaveable(currentPet.id) {
        mutableStateOf(
            if (dailyChecksLogged(currentPet.id, today, petLogs) > 0) WellnessWindow.TODAY.name
            else WellnessWindow.WEEK.name
        )
    }
    val wellnessWindow = WellnessWindow.valueOf(wellnessWindowName)
    val wellness = remember(currentPet, petLogs, upcomingCare, today, weightRange, wellnessWindow) {
        wellnessSummary(currentPet, wellnessWindow, petLogs, today, upcomingCare, weightRange)
    }
    val petCare = remember(currentPet, petLogs, upcomingCare, today) {
        petCareScore(currentPet, WellnessWindow.WEEK, petLogs, upcomingCare, today)
    }
    var showCareDetails by rememberSaveable(currentPet.id) { mutableStateOf(false) }
    val selectedFactor = WellnessFactor.entries.firstOrNull { factor ->
        type == factor.logType && (factor != WellnessFactor.VACCINES || section == PetLogSection.MEDICAL)
    }

    LaunchedEffect(savedMessage) {
        val message = savedMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        onSavedMessageShown()
    }
    LaunchedEffect(undoMessage) {
        val message = undoMessage ?: return@LaunchedEffect
        var undone = false
        try {
            undone = snackbarHostState.showSnackbar(
                message = message,
                actionLabel = "Undo",
                duration = SnackbarDuration.Short
            ) == SnackbarResult.ActionPerformed
        } finally {
            // Also runs when the profile closes mid-snackbar, so a removal is never lost.
            if (undone) onUndo() else onUndoWindowEnded()
        }
    }
    LaunchedEffect(section, query, dateWindow, type, selectedMonthText) {
        val filter = listOf(section, query, dateWindow, type, selectedMonthText)
        val monthChanged = previousHistoryFilter?.lastOrNull() != selectedMonthText
        if (previousHistoryFilter != null && previousHistoryFilter != filter) {
            visibleHistoryCount = INITIAL_HISTORY_COUNT
        }
        previousHistoryFilter = filter
        if (monthChanged && selectedMonthText != null) listState.animateScrollToItem(FILTERS_ITEM_INDEX, belowTopBarOffset)
    }

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(modifier = Modifier.fillMaxSize().background(colors.background)) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                state = listState,
                contentPadding = PaddingValues(bottom = 116.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item(key = "hero") { PetLogsHero(currentPet) }
                item(key = "status") {
                    val activePlan = interventionState?.intervention?.takeIf { it.resolution == null }
                    val followUpType = currentCare.furiAssessment?.nextCheck
                    val followsPlan = shouldLogPlanFollowUp(activePlan, followUpType, currentCare.isUrgent)
                    FuriProfileRecommendation(
                        card = currentCare,
                        onLogUpdate = {
                            val due = scheduledCare.firstOrNull { !it.dueOn.isAfter(today) }
                            when {
                                followsPlan && activePlan != null -> onInterventionFollowUp(activePlan)
                                currentCare.hasScheduledDueCare && due != null -> {
                                    onOpenFollowUp()
                                    selectedCare = due
                                }
                                else -> showLogSheet = true
                            }
                        },
                        onAskFuri = onAskAi,
                        isPlanFollowUp = followsPlan,
                        modifier = Modifier.padding(horizontal = 16.dp).offset(y = (-22).dp)
                    )
                }
                if (SHOW_SCORE_CARDS) item(key = "wellness") {
                    PetWellnessCard(
                        petName = currentPet.name,
                        summary = wellness,
                        onWindowChange = { wellnessWindowName = it.name },
                        selectedFactor = selectedFactor,
                        onFactorClick = { factor ->
                            if (factor == selectedFactor) {
                                type = null
                                section = PetLogSection.ALL
                            } else {
                                section = if (factor == WellnessFactor.VACCINES) PetLogSection.MEDICAL
                                    else PetLogSection.DAILY
                                type = factor.logType
                                scope.launch { listState.animateScrollToItem(FILTERS_ITEM_INDEX, belowTopBarOffset) }
                            }
                        },
                        careScore = petCare,
                        tone = currentCare.health,
                        showCareDetails = showCareDetails,
                        onToggleCareDetails = { showCareDetails = !showCareDetails },
                        modifier = Modifier.padding(horizontal = 16.dp).offset(y = (-12).dp)
                    )
                }
                if (onAssess != null && assessmentState !is FuriAssessmentState.Ready) {
                    item(key = "furi_assessment_action") {
                        FuriAssessmentAction(
                            petName = currentPet.name,
                            state = assessmentState,
                            onAssess = onAssess,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                }
                if (interventionState != null) {
                    item(key = "furi_intervention") {
                        val planned = remember(currentCare, petLogs, today) {
                            currentCare.interventionPlan(petLogs, today)
                        }
                        val tracked = interventionState.intervention
                        val progress = remember(tracked, petLogs, today, currentCare.isUrgent) {
                            tracked?.let { interventionProgress(it, petLogs, today, currentCare.isUrgent) }
                        }
                        FuriInterventionCard(
                            state = interventionState,
                            offer = planned,
                            progress = progress,
                            onStart = onStartIntervention,
                            onFollowUp = onInterventionFollowUp,
                            onClose = onCloseIntervention,
                            onReload = onReloadIntervention,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                }
                item(key = "actions") {
                    PetProfileActionRow(
                        onOpenPassport = onOpenVaccinations,
                        onOpenCareDates = onOpenCareDates,
                        onAskAi = onAskAi,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
                item(key = "filters") {
                    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                        PetLogFilterBar(
                            section = section,
                            query = query,
                            filtersActive = selectedMonth != null ||
                                dateWindow != PetLogDateWindow.ANY || type != null,
                            onSectionChange = {
                                section = it
                                type = null
                            },
                            onQueryChange = { query = it },
                            onOpenFilters = { showHistoryFilters = true }
                        )
                    }
                }
                if (timelineRows.isEmpty()) {
                    item(key = "empty") {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Pets, contentDescription = null,
                                tint = colors.primary)
                            Text(if (petLogs.isEmpty()) "No updates yet" else "No logs match this view",
                                style = MaterialTheme.typography.titleMedium)
                            Text(if (petLogs.isEmpty()) "Use Log an update to start ${currentPet.name}'s care timeline."
                                else "Try another month, filter, or search term.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onSurfaceVariant)
                        }
                    }
                } else {
                    items(timelineRows, key = { it.key }) { row ->
                        when (row) {
                            is PetTimelineRow.DateHeading -> Box(
                                modifier = Modifier.animateItem(fadeOutSpec = null).padding(horizontal = 16.dp)
                            ) { PetLogDateHeader(row.date, today) }
                            is PetTimelineRow.Entry -> Box(
                                modifier = Modifier.animateItem(fadeOutSpec = null).padding(horizontal = 16.dp)
                            ) {
                                PetLogTimelineCard(
                                    log = row.log,
                                    petSpecies = currentPet.species,
                                    highlighted = currentCare.sourceLogId == row.log.id,
                                    highlightUrgent = currentCare.isUrgent,
                                    hasFollowUp = row.log.id in followUpsBySourceId,
                                    onViewFollowUp = followUpsBySourceId[row.log.id]
                                        ?.let { followUp -> { linkedUpdate = followUp } },
                                    onReview = { onReviewLog(row.log) },
                                    onEdit = { onEditLog(row.log) },
                                    onDelete = { pendingDelete = row.log }
                                )
                            }
                        }
                    }
                }
                if (history.remainingCount > 0) {
                    item(key = "history_more") {
                        Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                            PetLogHistoryMore(
                                remainingCount = history.remainingCount,
                                onClick = { visibleHistoryCount += HISTORY_PAGE_SIZE }
                            )
                        }
                    }
                }
                item(key = "profile_facts") {
                    Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                        PetProfileFactsCard(
                            pet = currentPet,
                            hasDewormLog = petLogs.any { it.type == LogType.DEWORM }
                        )
                    }
                }
            }
            PetLogUpdateDock(
                onClick = { showLogSheet = true },
                modifier = Modifier.align(Alignment.BottomCenter)
                    .background(Brush.verticalGradient(listOf(colors.background.copy(alpha = 0.6f), colors.background)))
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            )
            AnimatedVisibility(
                visible = showFindShortcut,
                modifier = Modifier.align(Alignment.BottomEnd)
                    .navigationBarsPadding().imePadding()
                    .padding(end = 16.dp, bottom = 100.dp),
                enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.94f),
                exit = fadeOut(tween(120))
            ) {
                PetLogFindShortcut(onClick = {
                    scope.launch { listState.animateScrollToItem(FILTERS_ITEM_INDEX, belowTopBarOffset) }
                })
            }
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.align(Alignment.BottomCenter)
                    .navigationBarsPadding().padding(bottom = 94.dp)
            )
            PetProfileTopBar(
                onBack = onClose,
                title = currentPet.name,
                solid = heroScrolledAway,
                careScore = petCare.score.takeIf { SHOW_SCORE_CARDS },
                onCareScoreClick = {
                    showCareDetails = true
                    scope.launch { listState.animateScrollToItem(WELLNESS_ITEM_INDEX, belowTopBarOffset) }
                }
            )
            if (showLogSheet) {
                PetLogUpdateSheet(
                    petName = currentPet.name,
                    suggestedType = suggestedType,
                    missingChecks = DAILY_CHECK_COUNT - dailyChecksLogged(currentPet.id, today, petLogs),
                    onDismiss = { showLogSheet = false },
                    onCategorySelected = { selected ->
                        showLogSheet = false
                        onLogClick(selected)
                    }
                )
            }
            if (showHistoryFilters) {
                PetLogHistoryFilterSheet(
                    months = monthOptions,
                    selectedMonth = selectedMonth,
                    dateWindow = dateWindow,
                    type = type,
                    onApply = { month, window, selectedType ->
                        selectedMonthText = month?.toString()
                        dateWindow = window
                        type = selectedType
                        if (selectedType == LogType.VACCINE || selectedType == LogType.DEWORM) {
                            section = PetLogSection.MEDICAL
                        } else if (selectedType != null && section == PetLogSection.MEDICAL) {
                            section = PetLogSection.DAILY
                        }
                        showHistoryFilters = false
                    },
                    onDismiss = { showHistoryFilters = false }
                )
            }
            linkedUpdate?.let { followUp ->
                PetLogLinkedUpdateDialog(log = followUp, onDismiss = { linkedUpdate = null })
            }
            selectedCare?.let { care ->
                ScheduledCareOutcomeSheet(
                    care = care,
                    today = today,
                    isSaving = isSavingFollowUp,
                    errorMessage = followUpError,
                    onDismiss = { selectedCare = null },
                    onSave = { action, note, nextDate ->
                        onSaveFollowUp(
                            CareFollowUpUpdate(
                                careId = care.id,
                                action = action,
                                outcome = note,
                                scheduledDueOn = care.dueOn,
                                loggedOn = today,
                                nextDueOn = nextDate
                            )
                        ) { selectedCare = null }
                    },
                    onRemove = { onRemoveScheduledCare(care) { selectedCare = null } }
                )
            }
            pendingDelete?.let { log ->
                AlertDialog(
                    onDismissRequest = { pendingDelete = null },
                    title = { Text("Delete this log?") },
                    text = { Text("This update will be removed from ${currentPet.name}'s timeline.") },
                    confirmButton = {
                        TextButton(onClick = {
                            pendingDelete = null
                            onDeleteLog(log)
                        }) { Text("Delete") }
                    },
                    dismissButton = {
                        TextButton(onClick = { pendingDelete = null }) { Text("Cancel") }
                    }
                )
            }
        }
    }
}

/** Fixed positions of the profile's leading items: hero, status, (wellness), actions, filters. */
private const val WELLNESS_ITEM_INDEX = 2
private val FILTERS_ITEM_INDEX = if (SHOW_SCORE_CARDS) 4 else 3
private val PROFILE_TOP_BAR_HEIGHT = 72.dp

private sealed interface PetTimelineRow {
    val key: String

    data class DateHeading(val date: LocalDate) : PetTimelineRow {
        override val key: String = "date_$date"
    }

    data class Entry(val log: LogEntry) : PetTimelineRow {
        override val key: String = "log_${log.id}"
    }
}
