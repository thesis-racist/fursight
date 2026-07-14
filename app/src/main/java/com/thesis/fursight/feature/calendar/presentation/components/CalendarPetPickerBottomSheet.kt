package com.thesis.fursight.feature.calendar.presentation.components

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.thesis.fursight.feature.calendar.presentation.state.CalendarPetFilterItem

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CalendarPetPickerBottomSheet(
    pets: List<CalendarPetFilterItem>,
    selectedPetId: String?,
    onSelectPet: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = MaterialTheme.colorScheme

    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface,
        tonalElevation = 0.dp
    ) {
        PetPickerSheet(
            pets = pets,
            selectedPetId = selectedPetId,
            onSelectPet = onSelectPet,
            onDismiss = onDismiss
        )
    }
}