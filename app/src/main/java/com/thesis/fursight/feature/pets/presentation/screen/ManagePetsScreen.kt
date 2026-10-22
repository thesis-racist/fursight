package com.thesis.fursight.feature.pets.presentation.screen

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.height
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.thesis.fursight.core.model.Pet
import com.thesis.fursight.core.model.Species
import com.thesis.fursight.feature.pets.domain.model.BreedCatalog
import com.thesis.fursight.feature.pets.presentation.components.ManagePetsCollection
import com.thesis.fursight.feature.pets.presentation.components.PetEditorBottomSheet
import com.thesis.fursight.feature.pets.presentation.components.PetsSkeleton
import com.thesis.fursight.feature.pets.presentation.components.SearchAndViewBar
import com.thesis.fursight.feature.pets.presentation.state.ManagePetsViewMode

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManagePetsScreen(
    pets: List<Pet>,
    selectedPetId: String?,
    careStatusByPetId: Map<String, String>,
    onSelectPet: (String) -> Unit,
    onDeletePet: (String) -> Unit,
    onUpsertPet: (Pet, String?, String?, (Boolean) -> Unit) -> Unit,
    onOpenVaccinations: (Pet) -> Unit,
    breedCatalog: BreedCatalog? = null,
    onEnsureBreedCatalog: () -> Unit = {},
    openAddPet: Boolean = false,
    onAddPetOpened: () -> Unit = {},
    isLoading: Boolean = false
) {
    val colors = MaterialTheme.colorScheme

    var editorOpen by remember { mutableStateOf(false) }
    var editingPet by remember { mutableStateOf<Pet?>(null) }
    var isSaving by remember { mutableStateOf(false) }
    var petToDelete by remember { mutableStateOf<Pet?>(null) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var speciesFilter by rememberSaveable { mutableStateOf<Species?>(null) }
    var viewMode by rememberSaveable { mutableStateOf(ManagePetsViewMode.GRID) }

    LaunchedEffect(openAddPet) {
        if (openAddPet) {
            editingPet = null
            editorOpen = true
            onAddPetOpened()
        }
    }

    LaunchedEffect(editorOpen) {
        if (editorOpen) onEnsureBreedCatalog()
    }

    val filteredPets = remember(pets, searchQuery, speciesFilter) {
        val query = searchQuery.trim()
        pets.filter { pet ->
            (speciesFilter == null || pet.species == speciesFilter) &&
                (query.isBlank() ||
                    pet.name.contains(query, ignoreCase = true) ||
                    pet.breed.contains(query, ignoreCase = true))
        }
    }

    if (isLoading) {
        PetsSkeleton(modifier = Modifier.fillMaxSize())
        return
    }

    Scaffold(
        containerColor = colors.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingPet = null
                    editorOpen = true
                },
                shape = CircleShape,
                containerColor = colors.primary,
                contentColor = colors.onPrimary
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Add pet")
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background)
                .padding(paddingValues)
                .padding(start = 16.dp, end = 16.dp, top = 12.dp)
        ) {
            if (pets.isEmpty()) {
                Column(
                    modifier = Modifier.fillMaxSize().testTag("pets_empty_state"),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        "No pets yet",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Tap + to add your first pet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant
                    )
                }
                return@Column
            }
            SearchAndViewBar(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                viewMode = viewMode,
                onViewModeChange = { viewMode = it }
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf(null to "All", Species.DOG to "Dogs", Species.CAT to "Cats")
                    .forEach { (species, label) ->
                        FilterChip(
                            selected = speciesFilter == species,
                            onClick = { speciesFilter = species },
                            label = { Text(label) }
                        )
                    }
                Spacer(Modifier.weight(1f))
                Text(
                    text = "${filteredPets.size} pet${if (filteredPets.size == 1) "" else "s"}",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.onSurfaceVariant
                )
            }
            Crossfade(targetState = viewMode, label = "Pet layout") { mode ->
                Box(Modifier.fillMaxSize()) {
                    ManagePetsCollection(
                        pets = pets,
                        filteredPets = filteredPets,
                        selectedPetId = selectedPetId,
                        careStatusByPetId = careStatusByPetId,
                        viewMode = mode,
                        onSelectPet = { pet ->
                            editingPet = pet
                            editorOpen = true
                        },
                        onEditPet = { pet ->
                            editingPet = pet
                            editorOpen = true
                        },
                        onDeletePet = { petToDelete = it },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }

    petToDelete?.let { pet ->
        AlertDialog(
            onDismissRequest = { petToDelete = null },
            title = { Text("Remove ${pet.name}?") },
            text = { Text("This removes the pet profile and its linked records. This cannot be undone.") },
            confirmButton = {
                TextButton(onClick = {
                    onDeletePet(pet.id)
                    petToDelete = null
                }) { Text("Remove", color = colors.error, fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = {
                TextButton(onClick = { petToDelete = null }) { Text("Cancel") }
            }
        )
    }

    if (editorOpen) {
        PetEditorBottomSheet(
            initialPet = editingPet,
            isSaving = isSaving,
            breedCatalog = breedCatalog,
            onDismiss = {
                if (!isSaving) {
                    editorOpen = false
                    editingPet = null
                }
            },
            onOpenVaccinations = {
                editingPet?.let { pet ->
                    editorOpen = false
                    editingPet = null
                    onOpenVaccinations(pet)
                }
            },
            onSave = { pet, newImageUri, oldImageUrl ->
                val wasNew = editingPet == null
                isSaving = true
                onUpsertPet(pet, newImageUri?.toString(), oldImageUrl) { saved ->
                    isSaving = false
                    if (saved) {
                        onSelectPet(pet.id)
                        editorOpen = false
                        editingPet = null
                        if (wasNew) onOpenVaccinations(pet)
                    }
                }
            }
        )
    }
}
