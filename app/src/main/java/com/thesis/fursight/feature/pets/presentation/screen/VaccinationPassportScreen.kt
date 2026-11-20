package com.thesis.fursight.feature.pets.presentation.screen

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Notes
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EventBusy
import androidx.compose.material.icons.rounded.EventRepeat
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.Medication
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Vaccines
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.thesis.fursight.core.model.Pet
import com.thesis.fursight.core.model.LogEntry
import com.thesis.fursight.core.model.ReproductiveStatus
import com.thesis.fursight.core.ui.components.icon
import com.thesis.fursight.core.ui.components.PrimaryActionButton
import com.thesis.fursight.core.ui.components.pressScale
import com.thesis.fursight.core.ui.theme.rememberAmbientMotionEnabled
import com.thesis.fursight.core.ui.theme.FursightTheme
import com.thesis.fursight.feature.pets.domain.model.VaccinationRecord
import com.thesis.fursight.feature.pets.domain.model.PassportRecordType
import com.thesis.fursight.feature.pets.domain.model.VaccineCatalog
import com.thesis.fursight.feature.pets.domain.model.VaccineOption
import com.thesis.fursight.feature.pets.presentation.components.VaccinationRecordForm
import com.thesis.fursight.feature.pets.presentation.state.PassportFilter
import com.thesis.fursight.feature.pets.presentation.state.PassportSection
import com.thesis.fursight.feature.pets.presentation.state.VaccineRecordStatus
import com.thesis.fursight.feature.pets.presentation.state.latestRecordFor
import com.thesis.fursight.feature.pets.presentation.state.passportOptions
import com.thesis.fursight.feature.pets.presentation.state.statusFor
import com.thesis.fursight.feature.pets.presentation.state.dewormingHistory
import com.thesis.fursight.feature.pets.presentation.state.DewormingHistoryItem
import com.thesis.fursight.feature.pets.presentation.viewmodel.VaccinationViewModel
import com.thesis.fursight.feature.pets.presentation.viewmodel.HealthPassportViewModel
import com.thesis.fursight.feature.pets.presentation.components.HealthHistoryPage
import com.thesis.fursight.feature.pets.presentation.components.SpecialConditionsPage
import com.thesis.fursight.feature.pets.presentation.components.VaccineGuidanceCard
import androidx.compose.material.icons.rounded.HistoryEdu
import androidx.compose.material.icons.rounded.Favorite
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel

private val Amber: Color @Composable @ReadOnlyComposable get() = FursightTheme.colors.warning
private val Violet: Color @Composable @ReadOnlyComposable get() = FursightTheme.colors.info
private val DateFormat = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.getDefault())

@Composable
fun VaccinationPassportScreen(
    pet: Pet,
    onBack: () -> Unit,
    onRecordSaved: (VaccinationRecord) -> Unit,
    earlierDewormLogs: List<LogEntry> = emptyList(),
    initialNote: String = "",
    startOnDeworming: Boolean = false,
    onRecordUpdated: (VaccinationRecord) -> Unit = {},
    onRecordDeleted: (VaccinationRecord) -> Unit = {},
    onHealthContextChanged: () -> Unit = {},
    viewModel: VaccinationViewModel = koinViewModel(),
    healthViewModel: HealthPassportViewModel = koinViewModel()
) {
    val colors = MaterialTheme.colorScheme
    val healthRecords by healthViewModel.records.collectAsState()
    val conditions by healthViewModel.conditions.collectAsState()
    val healthLoading by healthViewModel.isLoading.collectAsState()
    val healthSaving by healthViewModel.isSaving.collectAsState()
    val healthError by healthViewModel.errorMessage.collectAsState()
    LaunchedEffect(pet.id) { healthViewModel.load(pet.id) }
    val records by viewModel.records.collectAsState()
    val catalog by viewModel.vaccineCatalog.collectAsStateWithLifecycle()
    val isLoading by viewModel.isLoading.collectAsState()
    val isSaving by viewModel.isSaving.collectAsState()
    val error by viewModel.errorMessage.collectAsState()
    var selectedVaccine by remember(pet.id) { mutableStateOf<VaccineOption?>(null) }
    var isAdding by remember(pet.id) { mutableStateOf(false) }
    var editingRecord by remember(pet.id) { mutableStateOf<VaccinationRecord?>(null) }
    var deletingRecord by remember(pet.id) { mutableStateOf<VaccinationRecord?>(null) }
    var filter by rememberSaveable(pet.id) { mutableStateOf(PassportFilter.ALL) }
    val pagerState = rememberPagerState(
        initialPage = if (startOnDeworming) 1 else 0,
        pageCount = { PassportSection.entries.size }
    )
    var activeFormSection by remember(pet.id) { mutableStateOf(PassportSection.VACCINES) }
    val draftNoteSection = if (startOnDeworming) PassportSection.DEWORMING else PassportSection.VACCINES
    var showSavedEffect by remember { mutableStateOf(false) }
    var draftNote by remember(pet.id) { mutableStateOf(initialNote) }
    var formSession by remember(pet.id) { mutableStateOf(0) }
    val scope = rememberCoroutineScope()
    val motionEnabled = rememberAmbientMotionEnabled()
    val vaccines = remember(pet.species, catalog) {
        catalog.options.takeIf { catalog.species == pet.species && it.isNotEmpty() }
            ?: VaccineCatalog.forSpecies(pet.species)
    }

    LaunchedEffect(pet.species) { viewModel.loadVaccineCatalog(pet.species) }

    LaunchedEffect(pet.id) { viewModel.load(pet.id) }
    LaunchedEffect(showSavedEffect) {
        if (showSavedEffect) {
            delay(1800)
            showSavedEffect = false
        }
    }

    fun goBack() {
        if (isSaving) return
        when {
            deletingRecord != null -> deletingRecord = null
            editingRecord != null -> editingRecord = null
            isAdding -> isAdding = false
            selectedVaccine != null -> selectedVaccine = null
            else -> {
                viewModel.clear()
                onBack()
            }
        }
    }

    BackHandler { goBack() }

    Column(
        modifier = Modifier.fillMaxSize().background(colors.background)
            .statusBarsPadding().navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 8.dp, end = 20.dp, top = 6.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = ::goBack, enabled = !isSaving) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
            Text(
                text = when {
                    editingRecord != null -> if (editingRecord?.recordType == PassportRecordType.DEWORMING)
                        "Edit deworming record" else "Edit vaccine record"
                    isAdding -> if (activeFormSection == PassportSection.DEWORMING)
                        "Add deworming record" else "Add vaccine record"
                    selectedVaccine != null -> selectedVaccine!!.name
                    else -> "Care passport"
                },
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        when {
            editingRecord != null || isAdding -> Box(Modifier.weight(1f)) {
                val record = editingRecord
                val recordType = record?.recordType ?: if (activeFormSection == PassportSection.DEWORMING)
                    PassportRecordType.DEWORMING else PassportRecordType.VACCINATION
                val formVaccine = when {
                    recordType == PassportRecordType.DEWORMING -> null
                    record != null -> vaccines.firstOrNull { it.name == record.vaccineName }
                        ?: vaccines.lastOrNull()
                    else -> selectedVaccine
                }
                VaccinationRecordForm(
                    pet = pet,
                    vaccine = formVaccine,
                    availableVaccines = vaccines,
                    recordType = recordType,
                    record = record,
                    formSession = formSession,
                    initialNote = if (activeFormSection == draftNoteSection) draftNote else "",
                    isSaving = isSaving,
                    errorMessage = error,
                    onSave = { record ->
                        val previousRecord = editingRecord
                        if (previousRecord == null) {
                            viewModel.add(record) { saved ->
                                isAdding = false
                                showSavedEffect = true
                                draftNote = ""
                                formSession += 1
                                if (activeFormSection == PassportSection.VACCINES &&
                                    selectedVaccine?.name == "Other vaccine") {
                                    selectedVaccine = VaccineOption(saved.vaccineName,
                                        "Vaccine recorded from your vet's card", "spark", discussWithVet = true)
                                }
                                onRecordSaved(saved)
                            }
                        } else {
                            viewModel.update(record) { saved ->
                                editingRecord = null
                                showSavedEffect = true
                                if (saved.recordType == PassportRecordType.VACCINATION) {
                                    selectedVaccine = vaccines.firstOrNull { it.name == saved.vaccineName }
                                        ?: VaccineOption(saved.vaccineName,
                                            "Vaccine recorded from your vet's card", "spark", discussWithVet = true)
                                }
                                onRecordUpdated(saved)
                            }
                        }
                    }
                )
            }
            selectedVaccine != null -> Box(Modifier.weight(1f)) {
                selectedVaccine?.let { vaccine ->
                    VaccineDetail(
                        pet = pet,
                        vaccine = vaccines.firstOrNull { it.name == vaccine.name } ?: vaccine,
                        records = records.filter {
                            it.recordType == PassportRecordType.VACCINATION && it.vaccineName == vaccine.name
                        },
                        showSavedEffect = showSavedEffect,
                        onEditRecord = { editingRecord = it },
                        onDeleteRecord = { deletingRecord = it },
                        onAddRecord = {
                            activeFormSection = PassportSection.VACCINES
                            isAdding = true
                        }
                    )
                }
            }
            else -> {
                PassportTabs(page = pagerState.currentPage, onSelect = { target ->
                    scope.launch {
                        if (motionEnabled) pagerState.animateScrollToPage(target)
                        else pagerState.scrollToPage(target)
                    }
                })
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.weight(1f).testTag("care_passport_pages"),
                    beyondViewportPageCount = 0
                ) { page ->
                    when (PassportSection.entries[page]) {
                        PassportSection.VACCINES -> PassportOverview(
                            pet = pet,
                            vaccines = vaccines,
                            records = records.filter { it.recordType == PassportRecordType.VACCINATION },
                            isLoading = isLoading,
                            filter = filter,
                            onFilterChange = { filter = it },
                            onVaccineClick = { selectedVaccine = it },
                            onAddRecord = {
                                activeFormSection = PassportSection.VACCINES
                                selectedVaccine = null
                                isAdding = true
                            },
                            onRetry = { viewModel.load(pet.id) },
                            hasError = error != null,
                            referenceUnavailable = catalog.isUnavailable,
                            onRetryReferences = { viewModel.loadVaccineCatalog(pet.species) },
                        )
                        PassportSection.HISTORY -> HealthHistoryPage(
                            pet = pet,
                            records = healthRecords,
                            isLoading = healthLoading,
                            isSaving = healthSaving,
                            errorMessage = healthError,
                            onRetry = { healthViewModel.load(pet.id) },
                            onSave = { record, isNew, onSaved ->
                                healthViewModel.saveRecord(record, isNew) {
                                    onHealthContextChanged()
                                    onSaved()
                                }
                            },
                            onDelete = { record, onDeleted ->
                                healthViewModel.deleteRecord(record) {
                                    onHealthContextChanged()
                                    onDeleted()
                                }
                            },
                            onAddPhoto = healthViewModel::addPhoto,
                            onDeletePhoto = healthViewModel::deleteAttachment,
                            loadPhotoUrl = healthViewModel::attachmentUrl,
                            onClearError = healthViewModel::clearError
                        )
                        PassportSection.CONDITIONS -> SpecialConditionsPage(
                            pet = pet,
                            conditions = conditions,
                            isLoading = healthLoading,
                            isSaving = healthSaving,
                            errorMessage = healthError,
                            onRetry = { healthViewModel.load(pet.id) },
                            onSave = { condition, isNew, onSaved ->
                                healthViewModel.saveCondition(condition, isNew) {
                                    onHealthContextChanged()
                                    onSaved()
                                }
                            },
                            onDelete = { condition, onDeleted ->
                                healthViewModel.deleteCondition(condition) {
                                    onHealthContextChanged()
                                    onDeleted()
                                }
                            },
                            onClearError = healthViewModel::clearError
                        )
                        PassportSection.DEWORMING -> DewormingOverview(
                            pet = pet,
                            records = records.filter { it.recordType == PassportRecordType.DEWORMING },
                            quickLogs = earlierDewormLogs,
                            isLoading = isLoading,
                            hasError = error != null,
                            showSavedEffect = showSavedEffect,
                            onRetry = { viewModel.load(pet.id) },
                            onEditRecord = { editingRecord = it },
                            onDeleteRecord = { deletingRecord = it },
                            onAddRecord = {
                                activeFormSection = PassportSection.DEWORMING
                                isAdding = true
                            }
                        )
                    }
                }
            }
        }
    }

    deletingRecord?.let { record ->
        AlertDialog(
            onDismissRequest = { if (!isSaving) deletingRecord = null },
            title = { Text("Delete ${if (record.recordType == PassportRecordType.DEWORMING) "deworming" else "vaccine"} record?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${record.vaccineName} · ${record.dateGiven.format(DateFormat)}")
                    Text("The linked pet log will also be deleted.")
                    error?.let { Text(it, color = colors.error) }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.delete(record) { deleted ->
                            deletingRecord = null
                            showSavedEffect = true
                            onRecordDeleted(deleted)
                        }
                    },
                    enabled = !isSaving
                ) { Text("Delete", color = colors.error) }
            },
            dismissButton = {
                TextButton(onClick = { deletingRecord = null }, enabled = !isSaving) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun PassportTabs(page: Int, onSelect: (Int) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp).testTag("care_passport_tabs"),
        shape = RoundedCornerShape(22.dp),
        color = colors.surfaceVariant.copy(alpha = 0.6f)
    ) {
        Row(Modifier.padding(4.dp).selectableGroup(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            PassportSection.entries.forEachIndexed { index, item ->
                val active = index == page
                val interactionSource = remember { MutableInteractionSource() }
                val container by animateColorAsState(
                    targetValue = if (active) colors.primary else Color.Transparent,
                    animationSpec = tween(200), label = "Passport tab container"
                )
                val content by animateColorAsState(
                    targetValue = if (active) colors.onPrimary else colors.onSurfaceVariant,
                    animationSpec = tween(200), label = "Passport tab content"
                )
                // Four sections fit on a phone only with the icon above the label.
                Column(
                    modifier = Modifier.weight(1f).heightIn(min = 56.dp)
                        .pressScale(interactionSource, 0.97f)
                        .clip(RoundedCornerShape(18.dp))
                        .background(container)
                        .selectable(
                            selected = active, interactionSource = interactionSource, indication = null,
                            role = Role.Tab, onClick = { onSelect(index) }
                        )
                        .padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        when (item) {
                            PassportSection.VACCINES -> Icons.Rounded.Vaccines
                            PassportSection.DEWORMING -> Icons.Rounded.Medication
                            PassportSection.HISTORY -> Icons.Rounded.HistoryEdu
                            PassportSection.CONDITIONS -> Icons.Rounded.Favorite
                        },
                        contentDescription = null, modifier = Modifier.size(20.dp), tint = content)
                    Text(item.label, modifier = Modifier.padding(top = 2.dp),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        color = content, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun StatusPill(status: ReproductiveStatus) {
    val colors = MaterialTheme.colorScheme
    Surface(shape = RoundedCornerShape(50), color = colors.surface.copy(alpha = 0.88f),
        border = BorderStroke(1.dp, colors.primary.copy(alpha = 0.22f))) {
        Row(Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Icon(status.icon, contentDescription = null, modifier = Modifier.size(15.dp), tint = colors.primary)
            Text(status.label, style = MaterialTheme.typography.labelMedium, color = colors.primary)
        }
    }
}

@Composable
private fun DewormingOverview(
    pet: Pet,
    records: List<VaccinationRecord>,
    quickLogs: List<LogEntry>,
    isLoading: Boolean,
    hasError: Boolean,
    showSavedEffect: Boolean,
    onRetry: () -> Unit,
    onEditRecord: (VaccinationRecord) -> Unit,
    onDeleteRecord: (VaccinationRecord) -> Unit,
    onAddRecord: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val latest = records.maxByOrNull { it.dateGiven }
    val history = dewormingHistory(records, quickLogs)
    val nextDue = latest?.nextDueOn
    val needsReview = nextDue != null && !nextDue.isAfter(LocalDate.now())
    val accent = if (needsReview) Amber else colors.primary
    val glow = if (needsReview) {
        val pulse = rememberInfiniteTransition(label = "Deworming due hint")
        val animated by pulse.animateFloat(
            initialValue = 0.16f, targetValue = 0.34f,
            animationSpec = infiniteRepeatable(tween(1400), RepeatMode.Reverse),
            label = "Deworming glow"
        )
        animated
    } else 0.16f

    Column(Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                start = 18.dp, end = 18.dp, top = 14.dp, bottom = 22.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "deworming_summary") {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = colors.surface,
                    border = BorderStroke(1.dp, accent.copy(alpha = glow + 0.12f)),
                    shadowElevation = 3.dp
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth()
                            .background(Brush.linearGradient(listOf(accent.copy(alpha = 0.11f), colors.surface)))
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(13.dp)) {
                            Box(Modifier.size(58.dp).clip(RoundedCornerShape(18.dp))
                                .background(accent.copy(alpha = glow)), contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.LocalHospital, contentDescription = null,
                                    tint = accent, modifier = Modifier.size(30.dp))
                            }
                            Column(Modifier.weight(1f)) {
                                Text(pet.name, style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold)
                                Text("Deworming history", style = MaterialTheme.typography.bodySmall,
                                    color = colors.onSurfaceVariant)
                            }
                            Crossfade(showSavedEffect, label = "Deworming saved") { saved ->
                                if (saved) Icon(Icons.Rounded.CheckCircle,
                                    contentDescription = "Record saved", tint = colors.primary)
                            }
                        }
                        Text(when {
                            isLoading -> "Loading treatments"
                            hasError -> "Records unavailable"
                            needsReview -> "Next date to review"
                            latest != null -> "Last treatment · ${latest.dateGiven.format(DateFormat)}"
                            history.isNotEmpty() -> "Earlier care logs available"
                            else -> "No treatment recorded yet"
                        }, style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold, color = accent)
                        if (nextDue != null) {
                            Text("Next date from vet · ${nextDue.format(DateFormat)}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onSurfaceVariant)
                        } else if (!isLoading && !hasError) {
                            Text("Add a treatment from your vet's record. Set a next date only when advised.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onSurfaceVariant)
                        }
                    }
                }
            }
            if (hasError) {
                item {
                    OutlinedButton(onClick = onRetry) { Text("Try again") }
                }
            } else if (isLoading) {
                item {
                    Box(Modifier.fillMaxWidth().padding(28.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
            } else {
                item {
                    Text("Treatment history", style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold)
                }
                if (history.isEmpty()) {
                    item {
                        Text("Your deworming records will appear here.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant)
                    }
                } else {
                    items(history, key = { it.key }) { entry ->
                        when (entry) {
                            is DewormingHistoryItem.Medical ->
                                DewormingRecordCard(
                                    record = entry.record,
                                    accent = accent,
                                    onEdit = { onEditRecord(entry.record) },
                                    onDelete = { onDeleteRecord(entry.record) }
                                )
                            is DewormingHistoryItem.QuickLog ->
                                DewormingQuickLogCard(log = entry.log)
                        }
                    }
                }
            }
            item {
                Surface(shape = RoundedCornerShape(17.dp),
                    color = colors.surfaceVariant.copy(alpha = 0.55f)) {
                    Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(9.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Info, contentDescription = null,
                            tint = colors.primary, modifier = Modifier.size(18.dp))
                        Text("Your veterinarian determines the treatment and schedule.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant)
                    }
                }
            }
        }
        Surface(color = colors.surface, shadowElevation = 8.dp) {
            PrimaryActionButton("Add deworming record", Icons.Rounded.Add, onAddRecord,
                Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp),
                enabled = !isLoading && !hasError)
        }
    }
}

@Composable
private fun DewormingRecordCard(
    record: VaccinationRecord,
    accent: Color,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    var expanded by rememberSaveable(record.id) { mutableStateOf(false) }
    Surface(
        onClick = { expanded = !expanded },
        modifier = Modifier.fillMaxWidth().animateContentSize(tween(220)),
        shape = RoundedCornerShape(19.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.65f))
    ) {
        Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = colors.primary)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(record.vaccineName, style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold)
                    Text(record.dateGiven.format(DateFormat),
                        style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                }
                IconButton(onClick = onEdit) {
                    Icon(Icons.Rounded.Edit, contentDescription = "Edit deworming record")
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Rounded.Delete, contentDescription = "Delete deworming record",
                        tint = colors.error)
                }
                Icon(Icons.Rounded.ChevronRight,
                    contentDescription = if (expanded) "Hide treatment details" else "Show treatment details",
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier.graphicsLayer { rotationZ = if (expanded) 90f else 0f })
            }
            record.nextDueOn?.let {
                Text("Next date from vet · ${it.format(DateFormat)}",
                    style = MaterialTheme.typography.labelSmall, color = accent)
            }
            if (expanded) {
                RecordDetailLines(record)
                if (!record.hasSavedDetails()) {
                    Text("No additional details saved.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun DewormingQuickLogCard(log: LogEntry) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(19.dp),
        color = colors.surfaceContainerLow,
        border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.55f))
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(15.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(Icons.Rounded.LocalHospital, contentDescription = null,
                tint = colors.primary, modifier = Modifier.size(22.dp))
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Earlier quick log", style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold)
                Text(log.date.format(DateFormat), style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant)
                Text(log.note.ifBlank { "Deworming recorded" },
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurface)
            }
        }
    }
}

@Composable
private fun PassportOverview(
    pet: Pet,
    vaccines: List<VaccineOption>,
    records: List<VaccinationRecord>,
    isLoading: Boolean,
    filter: PassportFilter,
    onFilterChange: (PassportFilter) -> Unit,
    onVaccineClick: (VaccineOption) -> Unit,
    onAddRecord: () -> Unit,
    onRetry: () -> Unit,
    hasError: Boolean,
    referenceUnavailable: Boolean,
    onRetryReferences: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val today = LocalDate.now()
    val visibleVaccines = passportOptions(vaccines, records, filter, today)
    Column(Modifier.fillMaxSize()) {
    LazyColumn(
        modifier = Modifier.weight(1f),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(
            start = 18.dp, end = 18.dp, top = 8.dp, bottom = 26.dp
        ),
        verticalArrangement = Arrangement.spacedBy(13.dp)
    ) {
        item(key = "passport_hero") {
            Box(
                modifier = Modifier.fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(Brush.linearGradient(listOf(colors.primary.copy(alpha = 0.15f),
                        colors.surface, FursightTheme.colors.info.copy(alpha = 0.10f))))
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Box(Modifier.size(90.dp).clip(CircleShape).background(colors.primary.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center) {
                        if (pet.imageUri.isNullOrBlank()) {
                            Icon(Icons.Rounded.Pets, contentDescription = null,
                                modifier = Modifier.size(42.dp), tint = colors.primary)
                        } else {
                            AsyncImage(model = pet.imageUri, contentDescription = "${pet.name}'s photo",
                                modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(pet.name, style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold)
                        Text(pet.breed, style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant, maxLines = 1)
                        pet.reproductiveStatus?.let { StatusPill(it) }
                        Surface(shape = RoundedCornerShape(50), color = colors.surface.copy(alpha = 0.88f),
                            border = BorderStroke(1.dp, colors.primary.copy(alpha = 0.22f))) {
                            Row(Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Shield, contentDescription = null,
                                    modifier = Modifier.size(15.dp), tint = colors.primary)
                                Text(when {
                                    isLoading -> "Loading records"
                                    hasError -> "Records unavailable"
                                    else -> "${records.size} record${if (records.size == 1) "" else "s"} saved"
                                },
                                    style = MaterialTheme.typography.labelMedium, color = colors.primary)
                            }
                        }
                    }
                }
            }
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                PassportFilter.entries.forEach { item ->
                    val active = item == filter
                    val containerColor by animateColorAsState(
                        targetValue = if (active) colors.primary else colors.surfaceVariant.copy(alpha = 0.65f),
                        animationSpec = tween(220),
                        label = "Passport filter"
                    )
                    Surface(
                        onClick = { onFilterChange(item) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(18.dp),
                        color = containerColor
                    ) {
                        Box(Modifier.padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                            Text(item.label, style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) colors.onPrimary else colors.onSurfaceVariant)
                        }
                    }
                }
            }
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.Pets, contentDescription = null, tint = colors.primary)
                Text(if (filter == PassportFilter.ALL) "Vaccines to explore" else filter.label,
                    style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
        }
        if (referenceUnavailable) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Showing the basic vaccine list. Source guidance is temporarily unavailable.",
                        style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                    TextButton(onClick = onRetryReferences) { Text("Reload vaccine guide") }
                }
            }
        }
        if (isLoading) {
            item { Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            } }
        } else if (hasError) {
            item {
                Surface(shape = RoundedCornerShape(20.dp), color = colors.errorContainer) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Records could not be loaded", fontWeight = FontWeight.SemiBold)
                        Text("Check your connection before adding a new record.")
                        OutlinedButton(onClick = onRetry) { Text("Try again") }
                    }
                }
            }
        } else {
            items(visibleVaccines, key = { it.name }) { vaccine ->
                    VaccineCatalogCard(
                        vaccine = vaccine,
                        latest = latestRecordFor(vaccine, records),
                        onClick = { onVaccineClick(vaccine) }
                    )
            }
            if (visibleVaccines.isEmpty()) {
                item {
                    Surface(shape = RoundedCornerShape(20.dp), color = colors.surface) {
                        Text("Nothing here yet. Explore another filter.",
                            modifier = Modifier.padding(20.dp), color = colors.onSurfaceVariant)
                    }
                }
            }
        }
        item {
            Surface(shape = RoundedCornerShape(18.dp), color = colors.surfaceVariant.copy(alpha = 0.55f)) {
                Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(9.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Info, contentDescription = null, tint = colors.primary,
                        modifier = Modifier.size(18.dp))
                    Text("Your veterinarian sets the care schedule. No record yet does not mean unvaccinated.",
                        style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                }
            }
        }
    }
    Surface(color = colors.surface, shadowElevation = 8.dp) {
        PrimaryActionButton("Add vaccine record", Icons.Rounded.Add, onAddRecord,
            Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 10.dp),
            enabled = !isLoading && !hasError)
    }
    }
}

@Composable
private fun VaccineCatalogCard(vaccine: VaccineOption, latest: VaccinationRecord?, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val status = statusFor(vaccine, latest, LocalDate.now())
    val isDue = status == VaccineRecordStatus.DUE_REVIEW
    val accent = when (status) {
        VaccineRecordStatus.DUE_REVIEW, VaccineRecordStatus.NO_RECORD -> Amber
        VaccineRecordStatus.RECORDED -> colors.primary
        else -> Violet
    }
    val dueAlpha = if (isDue) {
        val pulse = rememberInfiniteTransition(label = "Due hint")
        val animatedAlpha by pulse.animateFloat(
            initialValue = 0.12f, targetValue = 0.29f,
            animationSpec = infiniteRepeatable(tween(1300), RepeatMode.Reverse), label = "Due glow"
        )
        animatedAlpha
    } else 0.12f
    Surface(
        modifier = Modifier.fillMaxWidth().animateContentSize(),
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        color = colors.surface,
        shadowElevation = 3.dp,
        border = BorderStroke(1.dp, accent.copy(alpha = if (isDue) 0.25f + dueAlpha else 0.13f))
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(54.dp).clip(RoundedCornerShape(17.dp))
                .background(accent.copy(alpha = if (isDue) dueAlpha else 0.11f)),
                contentAlignment = Alignment.Center) {
                Icon(if (vaccine.icon == "shield") Icons.Rounded.Shield else Icons.Rounded.Vaccines,
                    contentDescription = null, tint = accent,
                    modifier = Modifier.size(29.dp).graphicsLayer {
                        val scale = if (isDue) 1f + (dueAlpha - 0.12f) * 0.3f else 1f
                        scaleX = scale
                        scaleY = scale
                    })
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(vaccine.name, style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(vaccine.protectsAgainst, style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant, maxLines = 2)
                vaccine.guidance?.let {
                    Text(it.category, style = MaterialTheme.typography.labelSmall, color = colors.primary)
                }
                Surface(shape = RoundedCornerShape(50), color = accent.copy(alpha = 0.12f)) {
                    Text(status.label, Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelSmall, color = accent,
                        fontWeight = FontWeight.SemiBold)
                }
                latest?.nextDueOn?.let {
                    Text("Next date from vet: ${it.format(DateFormat)}",
                        style = MaterialTheme.typography.labelSmall, color = accent)
                }
            }
            Icon(Icons.Rounded.ChevronRight, contentDescription = null,
                tint = colors.onSurfaceVariant, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun VaccineDetail(
    pet: Pet,
    vaccine: VaccineOption,
    records: List<VaccinationRecord>,
    showSavedEffect: Boolean,
    onEditRecord: (VaccinationRecord) -> Unit,
    onDeleteRecord: (VaccinationRecord) -> Unit,
    onAddRecord: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val latest = records.maxByOrNull { it.dateGiven }
    val isDue = statusFor(vaccine, latest, LocalDate.now()) == VaccineRecordStatus.DUE_REVIEW
    val statusAccent = if (isDue) Amber else colors.primary
    val shieldScale by animateFloatAsState(
        targetValue = if (showSavedEffect) 1.12f else 1f,
        animationSpec = spring(dampingRatio = 0.56f),
        label = "Saved shield"
    )
    val shieldHalo by animateColorAsState(
        targetValue = colors.primary.copy(alpha = if (showSavedEffect) 0.38f else 0.25f),
        animationSpec = tween(360),
        label = "Saved halo"
    )
    Column(Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                start = 18.dp, end = 18.dp, top = 18.dp, bottom = 18.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(Modifier.size(154.dp).clip(CircleShape)
                        .background(Brush.radialGradient(listOf(shieldHalo,
                            colors.primary.copy(alpha = 0.04f)))), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Shield, contentDescription = null,
                            modifier = Modifier.size(88.dp).graphicsLayer {
                                scaleX = shieldScale
                                scaleY = shieldScale
                            }, tint = colors.primary)
                        Crossfade(showSavedEffect, modifier = Modifier.align(Alignment.TopEnd),
                            label = "Saved sparkle") { visible ->
                            if (visible) Icon(Icons.Rounded.CheckCircle, contentDescription = "Record saved",
                                tint = colors.primary, modifier = Modifier.size(32.dp))
                        }
                    }
                    Text(vaccine.name, style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold)
                    Text(vaccine.protectsAgainst, style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant)
                    Text("${pet.name} · ${pet.species.name.lowercase().replaceFirstChar { it.uppercase() }}",
                        style = MaterialTheme.typography.labelMedium, color = colors.primary)
                    pet.reproductiveStatus?.let { StatusPill(it) }
                }
            }
            item {
                Surface(shape = RoundedCornerShape(22.dp), color = statusAccent.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, statusAccent.copy(alpha = 0.25f))) {
                    Column(Modifier.fillMaxWidth().padding(17.dp),
                        verticalArrangement = Arrangement.spacedBy(11.dp)) {
                        Text(when {
                            isDue -> "Next date to review"
                            latest != null -> "Latest record"
                            else -> "No record yet"
                        }, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
                            color = statusAccent)
                        if (latest != null) {
                            DetailLine("Date given", latest.dateGiven.format(DateFormat),
                                Icons.Rounded.CalendarMonth)
                            RecordDetailLines(latest)
                        } else {
                            Text("Add a record from your pet's vaccination card.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onSurfaceVariant)
                        }
                    }
                }
            }
            item {
                Surface(shape = RoundedCornerShape(20.dp), color = colors.surface,
                    border = BorderStroke(1.dp, colors.outlineVariant)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("About this vaccine", style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold)
                        Text(if (vaccine.name == "Other vaccine" ||
                            vaccine.protectsAgainst == "Vaccine recorded from your vet's card")
                            "Use the vaccine name and dates from your veterinarian's record."
                            else "Helps protect against ${vaccine.protectsAgainst.lowercase()}.",
                            style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                        if (vaccine.discussWithVet && vaccine.name != "Other vaccine") {
                            Text("Ask your veterinarian whether this vaccine fits ${pet.name}'s risks.",
                                style = MaterialTheme.typography.bodySmall, color = Violet)
                        }
                    }
                }
            }
            vaccine.guidance?.let { guidance ->
                item { VaccineGuidanceCard(guidance) }
            }
            item {
                Text("Record history", style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold)
            }
            if (records.isEmpty()) {
                item { Text("No doses recorded in FurSight.", color = colors.onSurfaceVariant) }
            } else {
                items(records.sortedByDescending { it.dateGiven }, key = { it.id }) { record ->
                    Surface(shape = RoundedCornerShape(18.dp), color = colors.surface,
                        border = BorderStroke(1.dp, colors.outlineVariant)) {
                        Row(Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = colors.primary)
                            Column {
                                Text(record.dateGiven.format(DateFormat), fontWeight = FontWeight.SemiBold)
                                Text(record.administeringVeterinarian ?: record.providerName
                                    ?: "Provider not entered",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.onSurfaceVariant)
                            }
                            IconButton(onClick = { onEditRecord(record) }) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Edit ${record.vaccineName} record")
                            }
                            IconButton(onClick = { onDeleteRecord(record) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete ${record.vaccineName} record",
                                    tint = colors.error)
                            }
                        }
                    }
                }
            }
        }
        Surface(color = colors.surface, shadowElevation = 8.dp) {
            PrimaryActionButton(if (records.isEmpty()) "Add record" else "Add another record",
                Icons.Rounded.Add, onAddRecord,
                Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp))
        }
    }
}

private fun VaccinationRecord.hasSavedDetails(): Boolean =
    providerName != null || administeringVeterinarian != null || prcNumber != null ||
        expiresOn != null || productName != null || notes.isNotBlank()

@Composable
private fun RecordDetailLines(record: VaccinationRecord) {
    record.productName?.let { DetailLine("Brand / product name", it, Icons.Rounded.Vaccines) }
    record.nextDueOn?.let { DetailLine("Next date from vet", it.format(DateFormat), Icons.Rounded.EventRepeat) }
    record.expiresOn?.let { DetailLine("Expiry date", it.format(DateFormat), Icons.Rounded.EventBusy) }
    record.providerName?.let { DetailLine("Clinic or hospital", it, Icons.Rounded.LocalHospital) }
    record.administeringVeterinarian?.let {
        DetailLine("Administering veterinarian", it, Icons.Rounded.Person)
    }
    record.prcNumber?.let { DetailLine("PRC No.", it, Icons.Rounded.Badge) }
    if (record.notes.isNotBlank()) DetailLine("Notes", record.notes, Icons.AutoMirrored.Rounded.Notes)
}

@Composable
private fun DetailLine(label: String, value: String, icon: ImageVector? = null) {
    val colors = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(7.dp),
            verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) Icon(icon, contentDescription = null, tint = colors.primary,
                modifier = Modifier.size(16.dp))
            Text(label, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
        }
        Text(value, style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold, color = colors.onSurface)
    }
}
