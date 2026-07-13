package com.thesis.fursight.feature.dashboard.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.thesis.fursight.feature.dashboard.presentation.screen.PetFilter

@Composable
internal fun PetFilterChips(
    selected: PetFilter,
    onSelected: (PetFilter) -> Unit
) {
    val colors = MaterialTheme.colorScheme

    val filterItems: List<Pair<PetFilter, String>> = listOf(
        PetFilter.ALL to "All",
        PetFilter.DOGS to "Dogs",
        PetFilter.CATS to "Cats",
        PetFilter.VACCINATED to "Vaccinated",
        PetFilter.NEEDS_VACCINE to "Needs vaccine"
    )

    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(filterItems) { (filter, label) ->
            FilterChip(
                selected = selected == filter,
                onClick = { onSelected(filter) },
                label = {
                    Text(label)
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = colors.primary.copy(alpha = 0.14f),
                    selectedLabelColor = colors.primary,
                    containerColor = colors.surfaceVariant,
                    labelColor = colors.onSurfaceVariant
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = selected == filter,
                    borderColor = colors.outlineVariant.copy(alpha = 0.55f),
                    selectedBorderColor = colors.primary.copy(alpha = 0.55f)
                )
            )
        }
    }
}