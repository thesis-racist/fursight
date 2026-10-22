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
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.thesis.fursight.core.model.LogEntry
import com.thesis.fursight.core.model.LogType
import com.thesis.fursight.core.model.Pet
import com.thesis.fursight.core.util.PetWeightStatus
import com.thesis.fursight.feature.dashboard.domain.model.CareFollowUpUpdate
import com.thesis.fursight.feature.dashboard.domain.model.UpcomingCare
import com.thesis.fursight.feature.dashboard.presentation.state.PetCareCardState
import com.thesis.fursight.feature.dashboard.presentation.state.PetLogDateWindow
import com.thesis.fursight.feature.dashboard.presentation.state.PetLogSection
import com.thesis.fursight.feature.dashboard.presentation.state.ProfileQuickLogType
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
    onDeleteLog: (LogEntry) -> Unit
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
    val showFindShortcut by remember { derivedStateOf { listState.firstVisibleItemIndex > 3 } }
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

    LaunchedEffect(savedMessage) {
        val message = savedMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        onSavedMessageShown()
    }
    LaunchedEffect(section, query, dateWindow, type, selectedMonthText) {
        val filter = listOf(section, query, dateWindow, type, selectedMonthText)
        val monthChanged = previousHistoryFilter?.lastOrNull() != selectedMonthText
        if (previousHistoryFilter != null && previousHistoryFilter != filter) {
            visibleHistoryCount = INITIAL_HISTORY_COUNT
        }
        previousHistoryFilter = filter
        if (monthChanged && selectedMonthText != null) listState.animateScrollToItem(2)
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
                    PetCareStatusPanel(
                        card = currentCare,
                        onAction = {
                            if (sourceLog != null) {
                                onReviewLog(sourceLog)
                            } else if (currentCare.weightAssessment?.status in setOf(
                                    PetWeightStatus.ABOVE_EXPECTED_RANGE,
                                    PetWeightStatus.BELOW_EXPECTED_RANGE
                                )) {
                                onLogClick(ProfileQuickLogType.Weight)
                            } else if (currentCare.hasScheduledDueCare) {
                                val due = scheduledCare.firstOrNull { !it.dueOn.isAfter(today) }
                                if (due != null) {
                                    onOpenFollowUp()
                                    selectedCare = due
                                } else {
                                    val medicalDue = upcomingCare.firstOrNull {
                                        it.petId == currentPet.id && !it.dueOn.isAfter(today)
                                    }
                                    if (medicalDue?.recordType == "VACCINATION" ||
                                        medicalDue?.recordType == "DEWORMING") {
                                        onOpenVaccinations()
                                    } else {
                                        showLogSheet = true
                                    }
                                }
                            } else {
                                showLogSheet = true
                            }
                        },
                        modifier = Modifier.padding(horizontal = 16.dp).offset(y = (-22).dp)
                    )
                }
                item(key = "vaccination_passport") {
                    Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)) {
                        PetVaccinationPassportLink(onClick = onOpenVaccinations)
                    }
                }
                if (scheduledCare.isNotEmpty()) {
                    item(key = "scheduled_care") {
                        Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                            ScheduledCareFollowUpSection(
                                items = scheduledCare,
                                today = today,
                                onUpdate = { care ->
                                    onOpenFollowUp()
                                    selectedCare = care
                                }
                            )
                        }
                    }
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
                                modifier = Modifier.animateItem().padding(horizontal = 16.dp)
                            ) { PetLogDateHeader(row.date, today) }
                            is PetTimelineRow.Entry -> Box(
                                modifier = Modifier.animateItem().padding(horizontal = 16.dp)
                            ) {
                                PetLogTimelineCard(
                                    log = row.log,
                                    petSpecies = currentPet.species,
                                    highlighted = currentCare.sourceLogId == row.log.id,
                                    resolved = row.log.id in followUpsBySourceId,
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
                    scope.launch { listState.animateScrollToItem(2) }
                })
            }
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.align(Alignment.BottomCenter)
                    .navigationBarsPadding().padding(bottom = 94.dp)
            )
            PetProfileTopBar(onBack = onClose, onAskAi = onAskAi)
            if (showLogSheet) {
                PetLogUpdateSheet(
                    petName = currentPet.name,
                    suggestedType = suggestedType,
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
                    }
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

private sealed interface PetTimelineRow {
    val key: String

    data class DateHeading(val date: LocalDate) : PetTimelineRow {
        override val key: String = "date_$date"
    }

    data class Entry(val log: LogEntry) : PetTimelineRow {
        override val key: String = "log_${log.id}"
    }
}
