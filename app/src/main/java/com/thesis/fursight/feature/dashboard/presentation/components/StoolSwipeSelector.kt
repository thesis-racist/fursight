package com.thesis.fursight.feature.dashboard.presentation.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.thesis.fursight.feature.dashboard.domain.model.StoolLevel

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun StoolSwipeSelector(
    selected: StoolLevel,
    onSelected: (StoolLevel) -> Unit
) {
    val levels = StoolLevel.entries
    val initialPage = levels.indexOf(selected).coerceAtLeast(0)
    val pagerState = rememberPagerState(
        initialPage = initialPage,
        pageCount = { levels.size }
    )

    LaunchedEffect(selected) {
        val index = levels.indexOf(selected)
        if (index >= 0 && pagerState.currentPage != index) {
            pagerState.animateScrollToPage(index)
        }
    }

    LaunchedEffect(pagerState.currentPage) {
        val level = levels.getOrNull(pagerState.currentPage) ?: return@LaunchedEffect
        if (level != selected) onSelected(level)
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 28.dp),
            pageSpacing = 12.dp
        ) { page ->
            val level = levels[page]
            val pageOffset = (
                    (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
                    ).absoluteValue

            val scale = 0.90f + (1f - pageOffset.coerceIn(0f, 1f)) * 0.10f
            val alpha = 0.62f + (1f - pageOffset.coerceIn(0f, 1f)) * 0.38f

            StoolSwipeCard(
                level = level,
                selected = page == pagerState.currentPage,
                modifier = Modifier.graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    this.alpha = alpha
                }
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        SwipePageIndicator(
            pageCount = levels.size,
            currentPage = pagerState.currentPage
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Swipe left or right to choose stool condition",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}