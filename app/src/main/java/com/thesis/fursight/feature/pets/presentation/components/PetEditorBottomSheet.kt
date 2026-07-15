package com.thesis.fursight.feature.pets.presentation.components

import android.net.Uri
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.thesis.fursight.core.model.Pet

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PetEditorBottomSheet(
    initialPet: Pet?,
    onDismiss: () -> Unit,
    onSave: (
        pet: Pet,
        imageUri: Uri?,
        oldImageUrl: String?
    ) -> Unit
) {
    val colors = MaterialTheme.colorScheme

    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface,
        tonalElevation = 0.dp,
        dragHandle = null
    ) {
        AddEditPetSheet(
            initialPet = initialPet,
            onDismiss = onDismiss,
            onSave = onSave
        )
    }
}