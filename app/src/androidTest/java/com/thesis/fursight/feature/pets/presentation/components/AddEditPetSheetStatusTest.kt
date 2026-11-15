package com.thesis.fursight.feature.pets.presentation.components

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.thesis.fursight.core.model.Pet
import com.thesis.fursight.core.model.ReproductiveStatus
import com.thesis.fursight.core.model.Species
import com.thesis.fursight.core.ui.theme.AppTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

class AddEditPetSheetStatusTest {
    @get:Rule val composeRule = createComposeRule()

    private val existing = Pet(
        id = "pet-1", species = Species.DOG, name = "Milo", breed = "Aspin",
        sex = "Male", birthDateMillis = 1_700_000_000_000L
    )

    private fun show(initial: Pet, onSave: (Pet) -> Unit) = composeRule.setContent {
        AppTheme {
            AddEditPetSheet(
                initialPet = initial, isSaving = false, breedCatalog = null, onDismiss = {},
                onSave = { pet, _, _ -> onSave(pet) }, onOpenVaccinations = {}
            )
        }
    }

    @Test
    fun test_existing_pet_without_status_saves_without_inventing_one() {
        var saved: Pet? = null
        show(existing) { saved = it }

        composeRule.onNodeWithText("Save").performClick()

        composeRule.runOnIdle { assertNull(saved?.reproductiveStatus) }
    }

    @Test
    fun test_chosen_status_is_saved_with_the_pet() {
        var saved: Pet? = null
        show(existing) { saved = it }

        // Milo is male, so Neutered is offered and Spayed is greyed out (ReproductiveStatus.fitsSex).
        composeRule.onNodeWithText("Neutered").performScrollTo().performClick()
        composeRule.onNodeWithText("Save").performClick()

        composeRule.runOnIdle { assertEquals(ReproductiveStatus.NEUTERED, saved?.reproductiveStatus) }
    }

    @Test
    fun test_saved_status_can_be_cleared() {
        var saved: Pet? = null
        show(existing.copy(reproductiveStatus = ReproductiveStatus.INTACT)) { saved = it }

        composeRule.onNodeWithText("Intact").performScrollTo().performClick()
        composeRule.onNodeWithText("Save").performClick()

        composeRule.runOnIdle { assertNull(saved?.reproductiveStatus) }
    }
}
