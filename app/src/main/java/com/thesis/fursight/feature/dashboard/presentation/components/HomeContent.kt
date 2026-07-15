package com.thesis.fursight.feature.dashboard.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.thesis.fursight.core.model.Pet
import com.thesis.fursight.feature.dashboard.presentation.state.PetFilter
import com.thesis.fursight.feature.dashboard.presentation.state.PetViewMode
import com.thesis.fursight.feature.dashboard.presentation.state.RecommendationHeroState

@Composable
internal fun HomeContent(
    pets: List<Pet>,
    filteredPets: List<Pet>,
    recommendationState: RecommendationHeroState,
    attentionNeeded: Int,
    vaccinesDue: Int,
    selectedFilter: PetFilter,
    viewMode: PetViewMode,
    onFilterSelected: (PetFilter) -> Unit,
    onViewModeChange: (PetViewMode) -> Unit,
    onGoManage: () -> Unit,
    onOpenAi: () -> Unit,
    onFindVet: () -> Unit,
    onOpenCalendar: () -> Unit,
    onPetSelected: (Pet) -> Unit
) {
    val colors = MaterialTheme.colorScheme

    val backgroundBrush = Brush.verticalGradient(
        colors = listOf(
            colors.background,
            colors.surfaceContainerLowest,
            colors.background
        )
    )

    val gridRows = remember(filteredPets) {
        filteredPets.chunked(2)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundBrush)
    ) {
        Scaffold(
            containerColor = Color.Transparent
        ) { innerPadding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 16.dp,
                    bottom = 24.dp
                ),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {


                item {
                    AccurateAiRecommendationHeroCard(
                        state = recommendationState,
                        onOpenRecommendation = onOpenAi,
                        onOpenRecords = onOpenCalendar
                    )
                }

                item {
                    Spacer(modifier = Modifier.height(12.dp))
                }

                item {
                    SlimPetCareOverviewCard(
                        petCount = pets.size,
                        attentionNeeded = attentionNeeded,
                        dueVaccines = vaccinesDue
                    )
                }

                item {
                    Spacer(modifier = Modifier.height(12.dp))
                }

                item {
                    QuickActionsRow(
                        onRecords = onOpenCalendar,
                        onFindVet = onFindVet,
                        onAiCare = onOpenAi
                    )
                }

                item {
                    Spacer(modifier = Modifier.height(16.dp))
                }

                item {
                    PremiumSectionShell {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Pets",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = colors.onSurface,
                                    fontWeight = FontWeight.SemiBold
                                )

                                Spacer(modifier = Modifier.height(2.dp))

                                Text(
                                    text = "${filteredPets.size} visible",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.onSurfaceVariant
                                )
                            }

                            ViewToggleButton(
                                current = viewMode,
                                onChange = onViewModeChange
                            )

                            Spacer(modifier = Modifier.width(8.dp))

                            TextButton(onClick = onGoManage) {
                                Text("Manage")
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        PetFilterChips(
                            selected = selectedFilter,
                            onSelected = onFilterSelected
                        )
                    }
                }

                when {
                    pets.isEmpty() -> {
                        item {
                            HomeEmptyStateCard(
                                title = "No pets added yet",
                                subtitle = "Add your first dog or cat to begin tracking care and logs.",
                                onGoManage = onGoManage
                            )
                        }
                    }

                    filteredPets.isEmpty() -> {
                        item {
                            HomeEmptyStateCard(
                                title = "No matching pets",
                                subtitle = "Try another filter to view more pets.",
                                onGoManage = null
                            )
                        }
                    }

                    viewMode == PetViewMode.LIST -> {
                        items(filteredPets, key = { it.id }) { pet ->
                            ModernPetListCard(
                                pet = pet,
                                onClick = {
                                    onPetSelected(pet)
                                }
                            )
                        }
                    }

                    else -> {
                        items(gridRows) { rowPets ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                rowPets.forEach { pet ->
                                    ModernPetGridCard(
                                        pet = pet,
                                        onClick = {
                                            onPetSelected(pet)
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                if (rowPets.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}