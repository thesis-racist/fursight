package com.thesis.fursight.feature.dashboard.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.thesis.fursight.feature.dashboard.presentation.state.CareBadge
import com.thesis.fursight.feature.dashboard.presentation.state.CareQuest
import com.thesis.fursight.feature.dashboard.presentation.state.CareQuestKind
import com.thesis.fursight.feature.dashboard.presentation.state.FuriAssessmentState
import com.thesis.fursight.feature.dashboard.presentation.state.OwnerCareScore
import com.thesis.fursight.feature.dashboard.presentation.state.PetCareCardState
import com.thesis.fursight.feature.dashboard.presentation.state.PetMoodState
import com.thesis.fursight.feature.dashboard.presentation.state.SHOW_SCORE_CARDS
import java.time.LocalDate

@Composable
internal fun HomeContent(
    cards: List<PetCareCardState>,
    quests: List<CareQuest>,
    today: LocalDate,
    isCareLoading: Boolean,
    hasCareError: Boolean,
    onGoManage: () -> Unit,
    onOpenAi: () -> Unit,
    onViewAll: () -> Unit,
    onPetSelected: (PetCareCardState) -> Unit,
    moodByPetId: Map<String, PetMoodState> = emptyMap(),
    ownerCare: OwnerCareScore? = null,
    badges: Set<CareBadge> = emptySet(),
    onQuestAction: (CareQuest) -> Unit = {},
    focusedPetId: String? = null,
    onFocusedPetChange: (String) -> Unit = {},
    /** Each increment scrolls Home back to the carousel (a concern reminder was tapped). */
    scrollToCarouselRequest: Int = 0,
    cardExtras: PetCardExtras = PetCardExtras(),
    furiAssessments: Map<String, FuriAssessmentState> = emptyMap()
) {
    val colors = MaterialTheme.colorScheme
    val backgroundBrush = Brush.verticalGradient(
        listOf(colors.background, colors.surfaceContainerLowest, colors.background)
    )
    val listState = rememberLazyListState()
    LaunchedEffect(scrollToCarouselRequest) {
        if (scrollToCarouselRequest > 0) listState.animateScrollToItem(0)
    }
    Box(modifier = Modifier.fillMaxSize().background(backgroundBrush)) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            state = listState,
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            item(key = "pet_carousel") {
                PetCareCarousel(
                    cards = cards,
                    onPetSelected = onPetSelected,
                    onViewAll = onViewAll,
                    onAddPet = onGoManage,
                    moodByPetId = moodByPetId,
                    focusedPetId = focusedPetId,
                    onFocusedPetChange = onFocusedPetChange,
                    extras = cardExtras
                )
            }
            val furiPet = cards.firstOrNull { it.isUrgent } ?: cards.firstOrNull {
                it.furiNextStep != null || furiAssessments[it.pet.id]?.isLoading == true
            } ?: cards.firstOrNull { furiAssessments[it.pet.id] != null }
            furiPet?.let { firstPet ->
                item(key = "furi_home_recommendation") {
                    val state = furiAssessments[firstPet.pet.id]
                    when {
                        firstPet.furiNextStep != null ->
                            FuriHomeRecommendation(firstPet, onOpenProfile = { onPetSelected(firstPet) })
                        state == FuriAssessmentState.Loading -> FuriAssessmentLoading(firstPet.pet.name)
                        state is FuriAssessmentState.Refreshing ->
                            FuriAssessmentLoading(firstPet.pet.name, previous = state.previous)
                        state != null ->
                            FuriHomeReviewStatus(firstPet.pet.name, state, onOpenProfile = { onPetSelected(firstPet) })
                    }
                }
            }
            // What to do next comes before how well it has been going.
            if (cards.isNotEmpty()) {
                item(key = "care_quests") {
                    CareQuestCard(
                        quests = quests,
                        petPhotos = cards.associate { it.pet.id to it.pet.imageUri },
                        today = today,
                        isLoading = isCareLoading,
                        hasError = hasCareError,
                        onQuestAction = onQuestAction
                    )
                }
            }
            if (SHOW_SCORE_CARDS && ownerCare != null && cards.isNotEmpty()) {
                item(key = "care_trophy") {
                    CareTrophyCard(
                        owner = ownerCare,
                        badges = badges,
                        pets = cards.map { it.pet },
                        nextStep = quests.firstOrNull { it.kind == CareQuestKind.DAILY_CHECKS }
                    )
                }
            }
        }
        FurSightAiDock(
            onClick = onOpenAi,
            modifier = Modifier.align(Alignment.BottomCenter).padding(horizontal = 16.dp, vertical = 8.dp)
        )
    }
}

@Composable
private fun FurSightAiDock(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = colors.primary,
        shadowElevation = 8.dp
    ) {
        Row(
            modifier = Modifier.background(
                Brush.horizontalGradient(listOf(colors.primary, colors.secondary, colors.primary))
            ).padding(horizontal = 16.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = colors.onPrimary,
                modifier = Modifier.size(26.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text("Ask FurSight AI", style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold, color = colors.onPrimary)
                Text("Get helpful insights about your pets",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onPrimary.copy(alpha = 0.9f))
            }
            Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null,
                tint = colors.onPrimary)
        }
    }
}
