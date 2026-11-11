package com.thesis.fursight.core.ui.logging.quicklog

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import kotlin.math.absoluteValue

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun AppetiteSwipeSelector(
    selected: AppetiteLevel,
    onSelected: (AppetiteLevel) -> Unit,
    onPick: () -> Unit = {}
) {
    val levels = AppetiteLevel.entries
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
        if (level != selected) {
            onSelected(level)
            onPick()
        }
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

            AppetiteSwipeCard(
                level = level,
                selected = page == pagerState.currentPage,
                modifier = Modifier.clickable(onClickLabel = "Choose ${level.label}") {
                    onSelected(level)
                    onPick()
                }.graphicsLayer {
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
            text = "Swipe to find the level, then tap the card to choose it",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}