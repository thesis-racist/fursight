package com.thesis.fursight.feature.pets.presentation.components

import android.net.Uri
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.thesis.fursight.core.model.Pet
import com.thesis.fursight.feature.pets.domain.model.BreedCatalog

@Composable
internal fun PetEditorBottomSheet(
    initialPet: Pet?,
    isSaving: Boolean,
    breedCatalog: BreedCatalog?,
    onDismiss: () -> Unit,
    onOpenVaccinations: () -> Unit,
    onSave: (
        pet: Pet,
        imageUri: Uri?,
        oldImageUrl: String?
    ) -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
            dismissOnClickOutside = false
        )
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            AddEditPetSheet(
                initialPet = initialPet,
                isSaving = isSaving,
                breedCatalog = breedCatalog,
                onDismiss = onDismiss,
                onOpenVaccinations = onOpenVaccinations,
                onSave = onSave
            )
        }
    }
}
