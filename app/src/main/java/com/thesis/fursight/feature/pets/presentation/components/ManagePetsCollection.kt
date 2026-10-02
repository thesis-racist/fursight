package com.thesis.fursight.feature.pets.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.thesis.fursight.core.model.Pet
import com.thesis.fursight.feature.pets.presentation.state.ManagePetsViewMode

@Composable
internal fun ManagePetsCollection(
    pets: List<Pet>,
    filteredPets: List<Pet>,
    selectedPetId: String?,
    careStatusByPetId: Map<String, String>,
    viewMode: ManagePetsViewMode,
    onSelectPet: (Pet) -> Unit,
    onEditPet: (Pet) -> Unit,
    onDeletePet: (Pet) -> Unit,
    modifier: Modifier = Modifier
) {
    val gridRows: List<List<Pet>> = remember(filteredPets) {
        filteredPets.chunked(2)
    }

    when {
        pets.isEmpty() -> {
            EmptyPetsState()
        }

        filteredPets.isEmpty() -> {
            EmptySearchState()
        }

        viewMode == ManagePetsViewMode.LIST -> {
            LazyColumn(
                modifier = modifier,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(
                    items = filteredPets,
                    key = { it.id }
                ) { pet ->
                    PetListCard(
                        pet = pet,
                        isSelected = pet.id == selectedPetId,
                        careStatus = careStatusByPetId[pet.id],
                        onClick = { onSelectPet(pet) },
                        onEdit = { onEditPet(pet) },
                        onDelete = { onDeletePet(pet) }
                    )
                }

                item {
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }

        else -> {
            LazyColumn(
                modifier = modifier,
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
                                isSelected = pet.id == selectedPetId,
                                careStatus = careStatusByPetId[pet.id],
                                onClick = { onSelectPet(pet) },
                                onEdit = { onEditPet(pet) },
                                onDelete = { onDeletePet(pet) },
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
