package com.thesis.fursight.feature.calendar.presentation.screen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.Vaccines
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonDefaults.textButtonColors
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.thesis.fursight.R
import com.thesis.fursight.feature.logs.domain.model.LogEntry
import com.thesis.fursight.feature.logs.domain.model.LogType
import com.thesis.fursight.feature.pets.domain.model.Species
import com.thesis.fursight.unrefactored.viewmodel.AppViewModel
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import com.thesis.fursight.feature.calendar.presentation.components.CalendarDayTile
import com.thesis.fursight.feature.calendar.presentation.components.CalendarEmptyStateCard
import com.thesis.fursight.feature.calendar.presentation.components.LogEntryCard
import com.thesis.fursight.feature.calendar.presentation.components.LogsHeader
import com.thesis.fursight.feature.calendar.presentation.components.ModernCalendar
import com.thesis.fursight.feature.calendar.presentation.components.MonthHeaderModern
import com.thesis.fursight.feature.calendar.presentation.components.PetPickerSheet
import com.thesis.fursight.feature.calendar.presentation.components.SelectedPetBanner
import com.thesis.fursight.feature.calendar.presentation.components.SmartFilterSection

private enum class CalendarPetFilterType {
    ALL,
    DOGS,
    CATS,
    SINGLE
}

internal data class CalendarPetFilterItem(
    val id: String,
    val name: String,
    val species: Species?,
    val imageUri: String?
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarScreen(
    vm: AppViewModel,
    onGoManage: () -> Unit
) {
    val state by vm.state.collectAsState()
    val colors = MaterialTheme.colorScheme

    var month by remember { mutableStateOf(YearMonth.now()) }
    var selectedDate by remember { mutableStateOf(LocalDate.now()) }

    var filterType by remember { mutableStateOf(CalendarPetFilterType.ALL) }
    var selectedPetId by remember { mutableStateOf<String?>(null) }
    var showPetPickerSheet by remember { mutableStateOf(false) }

    val petItems = remember(state.pets) {
        state.pets.map { pet ->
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

    val logsForDate = remember(state.logs, selectedDate, filteredPetIds) {
        state.logs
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
        if (state.pets.isEmpty()) {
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
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = colors.surface,
                    border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.30f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        ModernCalendar(
                            month = month,
                            selected = selectedDate,
                            hasLog = { date ->
                                state.logs.any { log ->
                                    log.date == date && log.petId in filteredPetIds
                                }
                            },
                            onSelect = { selectedDate = it }
                        )
                    }
                }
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
                    val pet = state.pets.find { it.id == entry.petId }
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
            val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

            ModalBottomSheet(
                onDismissRequest = { showPetPickerSheet = false },
                sheetState = sheetState,
                containerColor = colors.surface,
                tonalElevation = 0.dp
            ) {
                PetPickerSheet(
                    pets = petItems,
                    selectedPetId = selectedPetId,
                    onSelectPet = { petId ->
                        selectedPetId = petId
                        filterType = CalendarPetFilterType.SINGLE
                        showPetPickerSheet = false
                    },
                    onDismiss = { showPetPickerSheet = false }
                )
            }
        }
    }
}

@Composable
private fun filterChipColors() = FilterChipDefaults.filterChipColors(
    selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
    containerColor = MaterialTheme.colorScheme.surfaceVariant
)

@Composable
private fun filterChipBorder(selected: Boolean): BorderStroke {
    val colors = MaterialTheme.colorScheme
    return BorderStroke(
        width = 1.dp,
        color = if (selected) colors.primary else colors.outline
    )
}

private fun formatLogType(raw: String): String {
    return raw
        .replace("_", " ")
        .lowercase()
        .replaceFirstChar { it.uppercase() }
}

private fun formatLogDate(createdAtMillis: Long): String {
    val dateTime = Instant.ofEpochMilli(createdAtMillis)
        .atZone(ZoneId.systemDefault())
        .toLocalDateTime()
    return dateTime.format(DateTimeFormatter.ofPattern("MMM d, yyyy"))
}

private fun formatLogTime(createdAtMillis: Long): String {
    val dateTime = Instant.ofEpochMilli(createdAtMillis)
        .atZone(ZoneId.systemDefault())
        .toLocalDateTime()
    return dateTime.format(DateTimeFormatter.ofPattern("h:mm a"))
}

private fun appetiteIconFromNote(note: String): Int {
    val value = note.lowercase()
    return when {
        "very poor" in value -> R.drawable.ic_appetite_very_poor
        "very good" in value -> R.drawable.ic_appetite_very_good
        "low" in value -> R.drawable.ic_appetite_low
        "good" in value -> R.drawable.ic_appetite_good
        "normal" in value -> R.drawable.ic_appetite_normal
        else -> R.drawable.ic_appetite_normal
    }
}

private fun stoolIconFromNote(note: String): Int {
    val value = note.lowercase()
    return when {
        "blood" in value -> R.drawable.ic_stool_blood
        "mucus" in value -> R.drawable.ic_stool_mucus
        "diarrhea" in value -> R.drawable.ic_stool_diarrhea
        "loose" in value -> R.drawable.ic_stool_loose
        "soft" in value -> R.drawable.ic_stool_soft
        "hard" in value -> R.drawable.ic_stool_hard
        "normal" in value -> R.drawable.ic_stool_normal
        else -> R.drawable.ic_stool_normal
    }
}

private fun energyEmotionIconFromNote(
    note: String,
    species: Species?
): Int {
    val value = note.lowercase()
    return when (species) {
        Species.CAT -> when {
            "joy" in value -> R.drawable.cat_joy
            "fear" in value -> R.drawable.cat_sad
            "anger" in value -> R.drawable.cat_anger
            "anxiety" in value -> R.drawable.cat_anxiety
            "love" in value || "affection" in value -> R.drawable.cat_love
            else -> R.drawable.ic_energy_cat
        }
        Species.DOG -> when {
            "joy" in value -> R.drawable.dog_joy
            "fear" in value -> R.drawable.dog_sad
            "anger" in value -> R.drawable.dog_anger
            "anxiety" in value -> R.drawable.dog_anxiety
            "love" in value || "affection" in value -> R.drawable.dog_love
            else -> R.drawable.ic_energy_dog
        }
        else -> R.drawable.ic_energy_dog
    }
}