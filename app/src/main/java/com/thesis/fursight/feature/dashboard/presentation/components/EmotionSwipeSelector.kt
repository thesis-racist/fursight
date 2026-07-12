package com.thesis.fursight.feature.dashboard.presentation.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.thesis.fursight.feature.dashboard.domain.model.Pet
import com.thesis.fursight.feature.dashboard.domain.model.PetEmotion
import com.thesis.fursight.feature.dashboard.presentation.model.emotionUiModel

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun EmotionSwipeSelector(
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