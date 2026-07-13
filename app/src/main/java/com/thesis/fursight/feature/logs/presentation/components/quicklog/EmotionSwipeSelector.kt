package com.thesis.fursight.feature.logs.presentation.components.quicklog

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.thesis.fursight.feature.dashboard.presentation.screen.PetEmotion
import com.thesis.fursight.feature.dashboard.presentation.screen.emotionUiModel
import com.thesis.fursight.feature.pets.domain.model.Pet

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun EmotionSwipeSelector(
    pet: Pet,
    selectedEmotion: PetEmotion,
    onSelectedEmotion: (PetEmotion) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val emotions = PetEmotion.entries
    val initialPage = emotions.indexOf(selectedEmotion).coerceAtLeast(0)

    val pagerState = rememberPagerState(
        initialPage = initialPage,
        pageCount = { emotions.size }
    )

    LaunchedEffect(selectedEmotion) {
        val index = emotions.indexOf(selectedEmotion)
        if (index >= 0 && pagerState.currentPage != index) {
            pagerState.animateScrollToPage(index)
        }
    }

    LaunchedEffect(pagerState.currentPage) {
        val emotion = emotions.getOrNull(pagerState.currentPage) ?: return@LaunchedEffect
        if (emotion != selectedEmotion) onSelectedEmotion(emotion)
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxWidth()
        ) { page ->
            val emotion = emotions[page]
            EmotionSwipeCard(
                pet = pet,
                emotion = emotion,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp)
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            emotions.forEachIndexed { index, emotion ->
                val selected = index == pagerState.currentPage
                Box(
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .size(if (selected) 10.dp else 8.dp)
                        .clip(CircleShape)
                        .background(
                            if (selected) emotionUiModel(emotion).accent
                            else colors.outline.copy(alpha = 0.35f)
                        )
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Swipe left or right to choose emotion",
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant
        )
    }
}