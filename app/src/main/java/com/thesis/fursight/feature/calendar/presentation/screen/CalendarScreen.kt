package com.thesis.fursight.feature.calendar.presentation.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.thesis.fursight.core.model.LogDraft
import com.thesis.fursight.core.model.LogEntry
import com.thesis.fursight.core.model.LogType
import com.thesis.fursight.core.model.Pet
import com.thesis.fursight.core.model.Species
import com.thesis.fursight.feature.calendar.presentation.components.CalendarAddSheet
import com.thesis.fursight.feature.calendar.presentation.components.CalendarAgendaCard
import com.thesis.fursight.feature.calendar.presentation.components.CalendarEmptyStateCard
import com.thesis.fursight.feature.calendar.presentation.components.CalendarMonthCard
import com.thesis.fursight.feature.calendar.presentation.components.CalendarSkeleton
import com.thesis.fursight.feature.calendar.presentation.state.CalendarCareItem
import com.thesis.fursight.feature.calendar.presentation.state.CalendarPetFilterType
import com.thesis.fursight.feature.calendar.presentation.state.agendaForDate
import com.thesis.fursight.feature.calendar.presentation.state.markersByDate
import com.thesis.fursight.feature.calendar.presentation.viewmodel.CalendarCareViewModel
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import org.koin.androidx.compose.koinViewModel

private val AgendaDate = DateTimeFormatter.ofPattern("EEE, MMM d", Locale.getDefault())
private const val INITIAL_CALENDAR_HISTORY_COUNT = 3

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CalendarScreen(
    pets: List<Pet>,
    logs: List<LogEntry>,
    care: List<CalendarCareItem>,
    isNoteSaving: Boolean,
    noteError: String?,
    onAddNote: (LogDraft, () -> Unit) -> Unit,
    onCareSaved: () -> Unit,
    onGoManage: () -> Unit,
    careViewModel: CalendarCareViewModel = koinViewModel()
) {
    val colors = MaterialTheme.colorScheme
    var monthText by rememberSaveable { mutableStateOf(YearMonth.now().toString()) }
    var dateText by rememberSaveable { mutableStateOf(LocalDate.now().toString()) }
    var filterType by rememberSaveable { mutableStateOf(CalendarPetFilterType.ALL) }
    var selectedPetId by rememberSaveable { mutableStateOf<String?>(null) }
    var showFilter by rememberSaveable { mutableStateOf(false) }
    var showAdd by rememberSaveable { mutableStateOf(false) }
    var historyExpanded by rememberSaveable(dateText, filterType, selectedPetId) { mutableStateOf(false) }
    val careSaving by careViewModel.isSaving.collectAsState()
    val careError by careViewModel.errorMessage.collectAsState()
    val month = remember(monthText) { YearMonth.parse(monthText) }
    val selectedDate = remember(dateText) { LocalDate.parse(dateText) }
    val visiblePetIds = remember(pets, filterType, selectedPetId) {
        when (filterType) {
            CalendarPetFilterType.ALL -> pets.map { it.id }.toSet()
            CalendarPetFilterType.DOGS -> pets.filter { it.species == Species.DOG }.map { it.id }.toSet()
            CalendarPetFilterType.CATS -> pets.filter { it.species == Species.CAT }.map { it.id }.toSet()
            CalendarPetFilterType.SINGLE -> setOfNotNull(selectedPetId)
        }
    }
    val markers = remember(visiblePetIds, logs, care) { markersByDate(visiblePetIds, logs, care) }
    val agenda = remember(selectedDate, visiblePetIds, logs, care) {
        agendaForDate(selectedDate, visiblePetIds, logs, care)
    }
    val petsById = remember(pets) { pets.associateBy { it.id } }
    val filterLabel = when (filterType) {
        CalendarPetFilterType.ALL -> "All pets"
        CalendarPetFilterType.DOGS -> "Dogs"
        CalendarPetFilterType.CATS -> "Cats"
        CalendarPetFilterType.SINGLE -> petsById[selectedPetId]?.name ?: "All pets"
    }
    val isLoading = pets.isEmpty()
    if (isLoading) {
        CalendarSkeleton(modifier = Modifier.fillMaxSize())
        return
    }
    fun moveMonth(offset: Long) {
        val next = month.plusMonths(offset)
        monthText = next.toString()
        dateText = next.atDay(1).toString()
    }

    Box(Modifier.fillMaxSize().background(colors.background)) {
        if (pets.isEmpty()) {
            Column(Modifier.fillMaxSize().padding(16.dp)) {
                CalendarEmptyStateCard(title = "Add a pet first",
                    subtitle = "Care dates and notes will appear here once you add a pet.",
                    buttonText = "Go to Pets", onClick = onGoManage)
            }
            return@Box
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(17.dp)
        ) {
            item(key = "controls") {
                Row(Modifier.fillMaxWidth().padding(top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Surface(onClick = { showFilter = true },
                        shape = RoundedCornerShape(50), color = colors.surface,
                        shadowElevation = 3.dp) {
                        Row(Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                            Icon(Icons.Rounded.Pets, contentDescription = null,
                                tint = colors.onSurfaceVariant, modifier = Modifier.size(19.dp))
                            Text(filterLabel, style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium)
                            Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null,
                                modifier = Modifier.size(18.dp))
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = {
                        dateText = LocalDate.now().toString()
                        monthText = YearMonth.now().toString()
                    }) { Text("Today", fontWeight = FontWeight.Bold) }
                }
            }
            item(key = "month") {
                CalendarMonthCard(month = month, selectedDate = selectedDate, markers = markers,
                    onSelectDate = {
                        dateText = it.toString()
                        monthText = YearMonth.from(it).toString()
                    },
                    onPreviousMonth = { moveMonth(-1) }, onNextMonth = { moveMonth(1) })
            }
            item(key = "history_title") {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("History", style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Text("${agenda.size} item${if (agenda.size == 1) "" else "s"}",
                            style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                    }
                    Text(selectedDate.format(AgendaDate), style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant)
                }
            }
            if (agenda.isEmpty()) {
                item(key = "empty") {
                    Surface(shape = RoundedCornerShape(20.dp), color = colors.surfaceVariant.copy(alpha = 0.5f)) {
                        Text("Nothing planned for this day.",
                            modifier = Modifier.padding(18.dp), color = colors.onSurfaceVariant)
                    }
                }
            } else {
                items(agenda.take(if (historyExpanded) agenda.size else INITIAL_CALENDAR_HISTORY_COUNT),
                    key = { it.id }) { item ->
                    CalendarAgendaCard(item, petsById[item.petId], selectedDate)
                }
                if (agenda.size > INITIAL_CALENDAR_HISTORY_COUNT) {
                    item(key = "history_expansion") {
                        TextButton(onClick = { historyExpanded = !historyExpanded },
                            modifier = Modifier.fillMaxWidth()) {
                            Text(if (historyExpanded) "See less" else "See more")
                            Icon(if (historyExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = null)
                        }
                    }
                }
            }
            item(key = "bottom_space") { Spacer(Modifier.size(88.dp)) }
        }

        FloatingActionButton(onClick = { careViewModel.clearError(); showAdd = true },
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 20.dp, bottom = 18.dp),
            shape = RoundedCornerShape(20.dp), containerColor = colors.primary,
            contentColor = colors.onPrimary) {
            Icon(Icons.Rounded.Add, contentDescription = "Add care date or note",
                modifier = Modifier.size(30.dp))
        }

        if (showFilter) {
            ModalBottomSheet(onDismissRequest = { showFilter = false }, containerColor = colors.surface) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("Show", style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 8.dp))
                    listOf("All pets" to CalendarPetFilterType.ALL,
                        "Dogs" to CalendarPetFilterType.DOGS,
                        "Cats" to CalendarPetFilterType.CATS).forEach { (label, type) ->
                        CalendarFilterOption(label, filterType == type) {
                            filterType = type; selectedPetId = null; showFilter = false
                        }
                    }
                    Text("One pet", style = MaterialTheme.typography.labelLarge,
                        color = colors.onSurfaceVariant,
                        modifier = Modifier.padding(top = 15.dp, bottom = 5.dp))
                    pets.forEach { pet ->
                        CalendarFilterOption(pet.name,
                            filterType == CalendarPetFilterType.SINGLE && selectedPetId == pet.id) {
                            filterType = CalendarPetFilterType.SINGLE
                            selectedPetId = pet.id
                            showFilter = false
                        }
                    }
                    Spacer(Modifier.size(16.dp))
                }
            }
        }
        if (showAdd) {
            CalendarAddSheet(pets = pets, initialDate = selectedDate,
                isSaving = isNoteSaving || careSaving, errorMessage = careError ?: noteError,
                onDismiss = { showAdd = false },
                onSchedule = { draft ->
                    careViewModel.schedule(draft) {
                        showAdd = false
                        onCareSaved()
                    }
                },
                onAddNote = { petId, date, time, text ->
                    onAddNote(LogDraft(petId = petId, date = date,
                        type = LogType.NOTES, note = text, loggedAtTime = time)) { showAdd = false }
                })
        }
    }
}

@Composable
private fun CalendarFilterOption(label: String, selected: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(onClick = onClick, modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(15.dp),
        color = if (selected) colors.primary.copy(alpha = 0.12f) else Color.Transparent) {
        Text(label, modifier = Modifier.padding(horizontal = 15.dp, vertical = 13.dp),
            color = if (selected) colors.primary else colors.onSurface,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal)
    }
}
