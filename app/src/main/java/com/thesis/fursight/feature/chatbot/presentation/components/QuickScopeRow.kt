package com.thesis.fursight.feature.chatbot.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.thesis.fursight.feature.chatbot.presentation.screen.QuickScope

@Composable
internal fun QuickScopeRow(
    selectedScope: QuickScope,
    onScopeSelected: (QuickScope) -> Unit,
    onClear: () -> Unit
) {
    val colors = MaterialTheme.colorScheme

    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FocusChip(
            text = "All",
            selected = selectedScope == QuickScope.ALL_PETS,
            onClick = { onScopeSelected(QuickScope.ALL_PETS) }
        )

        FocusChip(
            text = "Cats",
            selected = selectedScope == QuickScope.CATS,
            onClick = { onScopeSelected(QuickScope.CATS) }
        )

        FocusChip(
            text = "Dogs",
            selected = selectedScope == QuickScope.DOGS,
            onClick = { onScopeSelected(QuickScope.DOGS) }
        )

        Surface(
            shape = RoundedCornerShape(100.dp),
            color = colors.surfaceContainerHigh,
            border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.45f)),
            modifier = Modifier.clickable(onClick = onClear)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Clear,
                    contentDescription = "Clear",
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )

                Spacer(modifier = Modifier.width(6.dp))

                Text(
                    text = "Clear",
                    color = colors.onSurfaceVariant,
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}