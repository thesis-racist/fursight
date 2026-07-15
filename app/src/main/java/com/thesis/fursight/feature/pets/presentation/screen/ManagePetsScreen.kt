package com.thesis.fursight.feature.pets.presentation.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.thesis.fursight.core.model.Pet
import com.thesis.fursight.feature.pets.presentation.components.ManagePetsCollection
import com.thesis.fursight.feature.pets.presentation.components.ManagePetsHeader
import com.thesis.fursight.feature.pets.presentation.components.PetEditorBottomSheet
import com.thesis.fursight.feature.pets.presentation.components.SearchAndViewBar
import com.thesis.fursight.feature.pets.presentation.state.ManagePetsViewMode

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManagePetsScreen(
    pets: List<Pet>,
    selectedPetId: String?,
    onSelectPet: (String) -> Unit,
    onDeletePet: (String) -> Unit,
    onUpsertPet: (Pet) -> Unit
) {
    val colors = MaterialTheme.colorScheme

    var editorOpen by remember { mutableStateOf(false) }
    var editingPet by remember { mutableStateOf<Pet?>(null) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var viewMode by rememberSaveable { mutableStateOf(ManagePetsViewMode.LIST) }

    val filteredPets: List<Pet> = remember(pets, searchQuery) {
        val normalizedQuery: String = searchQuery.trim()
        if (normalizedQuery.isBlank()) {
            pets
        } else {
            pets.filter { pet ->
                pet.name.contains(normalizedQuery, ignoreCase = true) ||
                        pet.breed.contains(normalizedQuery, ignoreCase = true) ||
                        pet.species.name.contains(normalizedQuery, ignoreCase = true) ||
                        pet.sex.contains(normalizedQuery, ignoreCase = true)
            }
        }
    }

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
                petCount = pets.size,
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

            ManagePetsCollection(
                pets = pets,
                filteredPets = filteredPets,
                selectedPetId = selectedPetId,
                viewMode = viewMode,
                onSelectPet = { pet ->
                    onSelectPet(pet.id)
                },
                onEditPet = { pet ->
                    editingPet = pet
                    editorOpen = true
                },
                onDeletePet = { pet ->
                    onDeletePet(pet.id)
                },
                modifier = Modifier.fillMaxSize()
            )

        }
    }

    if (editorOpen) {
        PetEditorBottomSheet(
            initialPet = editingPet,
            onDismiss = {
                editorOpen = false
                editingPet = null
            },
            onSave = { pet, _, _ ->
                onUpsertPet(pet)
                onSelectPet(pet.id)
                editorOpen = false
                editingPet = null
            }
        )
    }
}