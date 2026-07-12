package com.thesis.fursight.feature.pets.presentation.screen

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.filled.Wc
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.thesis.fursight.feature.pets.domain.model.Pet
import com.thesis.fursight.feature.pets.domain.model.Species
import com.thesis.fursight.unrefactored.viewmodel.AppViewModel
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import com.thesis.fursight.feature.pets.presentation.components.AddEditPetSheet
import com.thesis.fursight.feature.pets.presentation.components.BirthDatePickerCard
import com.thesis.fursight.feature.pets.presentation.components.BreedAutocomplete
import com.thesis.fursight.feature.pets.presentation.components.EmptyPetsState
import com.thesis.fursight.feature.pets.presentation.components.EmptySearchState
import com.thesis.fursight.feature.pets.presentation.components.FormSection
import com.thesis.fursight.feature.pets.presentation.components.ManagePetsHeader
import com.thesis.fursight.feature.pets.presentation.components.MetaChip
import com.thesis.fursight.feature.pets.presentation.components.PetGridCard
import com.thesis.fursight.feature.pets.presentation.components.SearchAndViewBar
import com.thesis.fursight.feature.pets.presentation.components.SexDropdown
import com.thesis.fursight.feature.pets.presentation.components.SheetTopHeader
import com.thesis.fursight.feature.pets.presentation.components.StatusChip
import com.thesis.fursight.feature.pets.presentation.components.StyledField
import com.thesis.fursight.feature.pets.presentation.components.VaccinationRow
import com.thesis.fursight.feature.pets.presentation.components.ViewModeToggle

private val DOG_BREEDS: List<String> = listOf(
    "Aspin",
    "Beagle",
    "Chihuahua",
    "Golden Retriever",
    "Husky",
    "Labrador",
    "Poodle",
    "Shih Tzu"
)

private val CAT_BREEDS: List<String> = listOf(
    "Domestic Shorthair",
    "Persian",
    "Siamese",
    "Maine Coon",
    "Ragdoll",
    "Bengal"
)

private enum class ManagePetsViewMode {
    LIST,
    GRID
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManagePetsScreen(vm: AppViewModel) {
    val state by vm.state.collectAsState()
    val colors = MaterialTheme.colorScheme

    var editorOpen by remember { mutableStateOf(false) }
    var editingPet by remember { mutableStateOf<Pet?>(null) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var viewMode by rememberSaveable { mutableStateOf(ManagePetsViewMode.LIST) }

    val filteredPets: List<Pet> = remember(state.pets, searchQuery) {
        val normalizedQuery: String = searchQuery.trim()
        if (normalizedQuery.isBlank()) {
            state.pets
        } else {
            state.pets.filter { pet ->
                pet.name.contains(normalizedQuery, ignoreCase = true) ||
                        pet.breed.contains(normalizedQuery, ignoreCase = true) ||
                        pet.species.name.contains(normalizedQuery, ignoreCase = true) ||
                        pet.sex.contains(normalizedQuery, ignoreCase = true)
            }
        }
    }

    val gridRows: List<List<Pet>> = remember(filteredPets) {
        filteredPets.chunked(2)
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    Scaffold(
        containerColor = colors.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background)
                .padding(paddingValues)
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            ManagePetsHeader(
                petCount = state.pets.size,
                onAddPet = {
                    editingPet = null
                    editorOpen = true
                }
            )

            Spacer(modifier = Modifier.height(14.dp))

            SearchAndViewBar(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                viewMode = viewMode,
                onViewModeChange = { viewMode = it }
            )

            Spacer(modifier = Modifier.height(14.dp))

            when {
                state.pets.isEmpty() -> {
                    EmptyPetsState()
                }

                filteredPets.isEmpty() -> {
                    EmptySearchState()
                }

                viewMode == ManagePetsViewMode.LIST -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(
                            items = filteredPets,
                            key = { it.id }
                        ) { pet ->
                            PetListCard(
                                pet = pet,
                                isSelected = pet.id == state.selectedPetId,
                                onClick = { vm.selectPet(pet.id) },
                                onEdit = {
                                    editingPet = pet
                                    editorOpen = true
                                },
                                onDelete = { vm.deletePet(pet.id) }
                            )
                        }

                        item {
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                    }
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(gridRows) { rowPets ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                rowPets.forEach { pet ->
                                    PetGridCard(
                                        pet = pet,
                                        isSelected = pet.id == state.selectedPetId,
                                        onClick = { vm.selectPet(pet.id) },
                                        onEdit = {
                                            editingPet = pet
                                            editorOpen = true
                                        },
                                onDelete = { vm.deletePet(pet.id) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                if (rowPets.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }

                        item {
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                    }
                }
            }
        }
    }

    if (editorOpen) {
        ModalBottomSheet(
            onDismissRequest = {
                editorOpen = false
                editingPet = null
            },
            sheetState = sheetState,
            containerColor = colors.surface,
            tonalElevation = 0.dp,
            dragHandle = null
        ) {
            val currentEditingPet = editingPet
            AddEditPetSheet(
                initialPet = currentEditingPet,
                onDismiss = {
                    editorOpen = false
                    editingPet = null
                },
                onSave = { pet, _, _ ->
                    vm.upsertPet(pet)
                    vm.selectPet(pet.id)
                    editorOpen = false
                    editingPet = null
                }
            )
        }
    }
}

private fun formatWeight(value: Double?): String {
    val safeValue: Double = value ?: 0.0
    return if (safeValue.rem(1.0) == 0.0) {
        safeValue.toInt().toString()
    } else {
        String.format(Locale.US, "%.1f", safeValue)
    }
}

private fun formatFullDate(value: Long): String {
    val formatter = SimpleDateFormat("MMMM dd, yyyy", Locale.getDefault())
    return formatter.format(Date(value))
}

private fun formatShortDate(value: Long): String {
    val formatter = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
    return formatter.format(Date(value))
}

private fun formatPetAge(birthDateMillis: Long): String {
    val birthCalendar: Calendar = Calendar.getInstance().apply {
        timeInMillis = birthDateMillis
    }
    val todayCalendar: Calendar = Calendar.getInstance()

    var years: Int = todayCalendar.get(Calendar.YEAR) - birthCalendar.get(Calendar.YEAR)
    var months: Int = todayCalendar.get(Calendar.MONTH) - birthCalendar.get(Calendar.MONTH)
    val days: Int = todayCalendar.get(Calendar.DAY_OF_MONTH) - birthCalendar.get(Calendar.DAY_OF_MONTH)

    if (days < 0) {
        months -= 1
    }

    if (months < 0) {
        years -= 1
        months += 12
    }

    if (years < 0) {
        years = 0
    }

    if (years == 0) {
        return when {
            months <= 0 -> "0 mo"
            months == 1 -> "1 mo"
            else -> "$months mos"
        }
    }

    return if (months <= 0) {
        if (years == 1) "1 yr" else "$years yrs"
    } else {
        val yearsText: String = if (years == 1) "1 yr" else "$years yrs"
        val monthsText: String = if (months == 1) "1 mo" else "$months mos"
        "$yearsText $monthsText"
    }
}

private fun defaultBirthDateMillis(): Long {
    val calendar: Calendar = Calendar.getInstance()
    calendar.add(Calendar.YEAR, -1)
    return calendar.timeInMillis
}