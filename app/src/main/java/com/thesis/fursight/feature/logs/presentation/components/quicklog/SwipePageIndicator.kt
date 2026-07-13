package com.thesis.fursight.feature.logs.presentation.components.quicklog

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp

@Composable
internal fun SwipePageIndicator(
    pageCount: Int,
    currentPage: Int
) {
    val colors = MaterialTheme.colorScheme

    Row(
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(pageCount) { index ->
            val selected = index == currentPage
            Box(
                modifier = Modifier
                    .padding(horizontal = 4.dp)
                    .size(
                        width = if (selected) 18.dp else 8.dp,
                        height = 8.dp
                    )
                    .clip(RoundedCornerShape(100.dp))
                    .background(
                        if (selected) colors.primary
                        else colors.outline.copy(alpha = 0.30f)
                    )
            )
        }
    }
}