package com.thesis.fursight.feature.calendar.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.thesis.fursight.feature.calendar.presentation.state.CalendarPetFilterItem
import com.thesis.fursight.feature.calendar.presentation.state.CalendarPetFilterType

@Composable
internal fun SmartFilterSection(
    pets: List<CalendarPetFilterItem>,
    filterType: CalendarPetFilterType,
    selectedPetId: String?,
    onSelectAll: () -> Unit,
    onSelectDogs: () -> Unit,
    onSelectCats: () -> Unit,
    onOpenPetPicker: () -> Unit,
    onClearSinglePet: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val selectedPetName = pets.find { it.id == selectedPetId }?.name

    Column {
        Text(
            text = "Filter by pet",
            style = MaterialTheme.typography.titleMedium,
            color = colors.onBackground,
            fontWeight = FontWeight.SemiBold
        )

        Spacer(Modifier.height(8.dp))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                FilterChip(
                    selected = filterType == CalendarPetFilterType.ALL,
                    onClick = onSelectAll,
                    label = { Text("All Pets") },
                    colors = filterChipColors(),
                    border = filterChipBorder(filterType == CalendarPetFilterType.ALL)
                )
            }

            item {
                FilterChip(
                    selected = filterType == CalendarPetFilterType.DOGS,
                    onClick = onSelectDogs,
                    label = { Text("Dogs") },
                    colors = filterChipColors(),
                    border = filterChipBorder(filterType == CalendarPetFilterType.DOGS)
                )
            }

            item {
                FilterChip(
                    selected = filterType == CalendarPetFilterType.CATS,
                    onClick = onSelectCats,
                    label = { Text("Cats") },
                    colors = filterChipColors(),
                    border = filterChipBorder(filterType == CalendarPetFilterType.CATS)
                )
            }

            item {
                FilterChip(
                    selected = filterType == CalendarPetFilterType.SINGLE,
                    onClick = onOpenPetPicker,
                    label = {
                        Text(
                            text = if (
                                filterType == CalendarPetFilterType.SINGLE &&
                                !selectedPetName.isNullOrBlank()
                            ) {
                                selectedPetName
                            } else {
                                "Choose Pet"
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Pets,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    colors = filterChipColors(),
                    border = filterChipBorder(filterType == CalendarPetFilterType.SINGLE)
                )
            }
        }

        if (
            filterType == CalendarPetFilterType.SINGLE &&
            !selectedPetName.isNullOrBlank()
        ) {
            Spacer(Modifier.height(10.dp))

            InputChip(
                selected = true,
                onClick = onOpenPetPicker,
                label = {
                    Text(
                        text = "Selected: $selectedPetName",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                trailingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Clear selected pet",
                        modifier = Modifier
                            .size(18.dp)
                            .clickable(onClick = onClearSinglePet)
                    )
                }
            )
        }
    }
}

@Composable
private fun filterChipColors() = FilterChipDefaults.filterChipColors(
    selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
    containerColor = MaterialTheme.colorScheme.surfaceVariant
)

@Composable
private fun filterChipBorder(selected: Boolean): BorderStroke {
    val colors = MaterialTheme.colorScheme
    return BorderStroke(
        width = 1.dp,
        color = if (selected) colors.primary else colors.outline
    )
}