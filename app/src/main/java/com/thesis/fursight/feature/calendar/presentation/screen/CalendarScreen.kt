package com.thesis.fursight.feature.calendar.presentation.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.thesis.fursight.core.model.LogEntry
import com.thesis.fursight.core.model.Pet
import com.thesis.fursight.core.model.Species
import com.thesis.fursight.core.ui.logging.LogEntryCard
import com.thesis.fursight.feature.calendar.presentation.components.CalendarEmptyStateCard
import com.thesis.fursight.feature.calendar.presentation.components.CalendarMonthCard
import com.thesis.fursight.feature.calendar.presentation.components.CalendarPetPickerBottomSheet
import com.thesis.fursight.feature.calendar.presentation.components.LogsHeader
import com.thesis.fursight.feature.calendar.presentation.components.MonthHeaderModern
import com.thesis.fursight.feature.calendar.presentation.components.SelectedPetBanner
import com.thesis.fursight.feature.calendar.presentation.components.SmartFilterSection
import com.thesis.fursight.feature.calendar.presentation.state.CalendarPetFilterItem
import com.thesis.fursight.feature.calendar.presentation.state.CalendarPetFilterType
import java.time.LocalDate
import java.time.YearMonth

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarScreen(
    pets: List<Pet>,
    logs: List<LogEntry>,
    onGoManage: () -> Unit
) {
    val colors = MaterialTheme.colorScheme

    var month by remember { mutableStateOf(YearMonth.now()) }
    var selectedDate by remember { mutableStateOf(LocalDate.now()) }

    var filterType by remember { mutableStateOf(CalendarPetFilterType.ALL) }
    var selectedPetId by remember { mutableStateOf<String?>(null) }
    var showPetPickerSheet by remember { mutableStateOf(false) }

    val petItems = remember(pets) {
        pets.map { pet ->
            CalendarPetFilterItem(
                id = pet.id,
                name = pet.name,
                species = pet.species,
                imageUri = pet.imageUri
            )
        }
    }

    val selectedPetName = remember(petItems, selectedPetId) {
        petItems.find { it.id == selectedPetId }?.name
    }

    val filteredPetIds = remember(petItems, filterType, selectedPetId) {
        when (filterType) {
            CalendarPetFilterType.ALL -> petItems.map { it.id }.toSet()
            CalendarPetFilterType.DOGS -> petItems
                .filter { it.species == Species.DOG }
                .map { it.id }
                .toSet()
            CalendarPetFilterType.CATS -> petItems
                .filter { it.species == Species.CAT }
                .map { it.id }
                .toSet()
            CalendarPetFilterType.SINGLE -> selectedPetId?.let { setOf(it) } ?: emptySet()
        }
    }

    val logsForDate = remember(logs, selectedDate, filteredPetIds) {
        logs
            .filter { it.date == selectedDate }
            .filter { it.petId in filteredPetIds }
            .sortedWith(
                compareByDescending<LogEntry> { it.createdAtMillis }
                    .thenByDescending { it.date }
                    .thenByDescending { it.id }
            )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        if (pets.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                Spacer(Modifier.height(20.dp))
                CalendarEmptyStateCard(
                    title = "Add a pet first",
                    subtitle = "Records and logs are linked to pets. Add your dog or cat to begin tracking activity and care updates.",
                    buttonText = "Go to Pets",
                    onClick = onGoManage
                )
            }
            return@Box
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { Spacer(Modifier.height(20.dp)) }

            item {
                SmartFilterSection(
                    pets = petItems,
                    filterType = filterType,
                    selectedPetId = selectedPetId,
                    onSelectAll = {
                        filterType = CalendarPetFilterType.ALL
                        selectedPetId = null
                    },
                    onSelectDogs = {
                        filterType = CalendarPetFilterType.DOGS
                        selectedPetId = null
                    },
                    onSelectCats = {
                        filterType = CalendarPetFilterType.CATS
                        selectedPetId = null
                    },
                    onOpenPetPicker = {
                        showPetPickerSheet = true
                    },
                    onClearSinglePet = {
                        filterType = CalendarPetFilterType.ALL
                        selectedPetId = null
                    }
                )
            }

            item {
                MonthHeaderModern(
                    month = month,
                    onPrev = { month = month.minusMonths(1) },
                    onNext = { month = month.plusMonths(1) }
                )
            }

            item {
                CalendarMonthCard(
                    month = month,
                    selectedDate = selectedDate,
                    hasLog = { date ->
                        logs.any { log ->
                            log.date == date &&
                                    log.petId in filteredPetIds
                        }
                    },
                    onSelectDate = {
                        selectedDate = it
                    }
                )
            }

            item {
                LogsHeader(
                    selectedDate = selectedDate,
                    logCount = logsForDate.size,
                    onJumpToday = {
                        selectedDate = LocalDate.now()
                        month = YearMonth.from(selectedDate)
                    }
                )
            }

            if (
                filterType == CalendarPetFilterType.SINGLE &&
                selectedPetId != null &&
                selectedPetName != null
            ) {
                item {
                    SelectedPetBanner(
                        petName = selectedPetName,
                        onChange = { showPetPickerSheet = true },
                        onClear = {
                            filterType = CalendarPetFilterType.ALL
                            selectedPetId = null
                        }
                    )
                }
            }

            if (logsForDate.isEmpty()) {
                item {
                    CalendarEmptyStateCard(
                        title = "No logs for this date",
                        subtitle = when (filterType) {
                            CalendarPetFilterType.ALL -> {
                                "There are no records available for the selected date. Try another date or add a new log."
                            }
                            CalendarPetFilterType.DOGS -> {
                                "No dog records were found for the selected date."
                            }
                            CalendarPetFilterType.CATS -> {
                                "No cat records were found for the selected date."
                            }
                            CalendarPetFilterType.SINGLE -> {
                                "No records were found for the selected pet on this date."
                            }
                        },
                        buttonText = "Today",
                        onClick = {
                            selectedDate = LocalDate.now()
                            month = YearMonth.from(selectedDate)
                        }
                    )
                }
            } else {
                items(
                    items = logsForDate,
                    key = { it.id }
                ) { entry ->
                    val pet = pets.find { it.id == entry.petId }
                    val petName = pet?.name ?: "Pet"
                    val petSpecies = pet?.species

                    LogEntryCard(
                        entry = entry,
                        petName = petName,
                        petSpecies = petSpecies
                    )
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }

        if (showPetPickerSheet) {
            CalendarPetPickerBottomSheet(
                pets = petItems,
                selectedPetId = selectedPetId,
                onSelectPet = { petId ->
                    selectedPetId = petId
                    filterType = CalendarPetFilterType.SINGLE
                    showPetPickerSheet = false
                },
                onDismiss = {
                    showPetPickerSheet = false
                }
            )
        }
    }
}