package com.thesis.fursight.feature.chatbot.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.thesis.fursight.feature.chatbot.presentation.state.QuickScope

@Composable
internal fun QuickScopeRow(
    selectedScope: QuickScope,
    isGeneralSelected: Boolean,
    onScopeSelected: (QuickScope) -> Unit,
    onGeneralSelected: () -> Unit
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FocusChip(
            text = "General",
            selected = isGeneralSelected,
            onClick = onGeneralSelected
        )
        FocusChip(
            text = "All",
            selected = !isGeneralSelected && selectedScope == QuickScope.ALL_PETS,
            onClick = { onScopeSelected(QuickScope.ALL_PETS) }
        )
        FocusChip(
            text = "Cats",
            selected = !isGeneralSelected && selectedScope == QuickScope.CATS,
            onClick = { onScopeSelected(QuickScope.CATS) }
        )
        FocusChip(
            text = "Dogs",
            selected = !isGeneralSelected && selectedScope == QuickScope.DOGS,
            onClick = { onScopeSelected(QuickScope.DOGS) }
        )
    }
}
