package com.thesis.fursight.feature.pets.presentation.screen

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import com.thesis.fursight.core.ui.theme.AppTheme
import org.junit.Rule
import org.junit.Test

class ManagePetsEmptyStateTest {
    @get:Rule val composeRule = createComposeRule()

    private fun setScreen(isLoading: Boolean) = composeRule.setContent {
        AppTheme {
            ManagePetsScreen(
                pets = emptyList(),
                selectedPetId = null,
                careStatusByPetId = emptyMap(),
                onSelectPet = {},
                onDeletePet = {},
                onUpsertPet = { _, _, _, saved -> saved(true) },
                onOpenVaccinations = {},
                isLoading = isLoading
            )
        }
    }

    @Test
    fun new_account_with_finished_load_shows_empty_state_not_skeleton() {
        setScreen(isLoading = false)

        composeRule.onNodeWithTag("pets_empty_state").assertExists()
        composeRule.onNodeWithText("No pets yet").assertExists()
    }

    @Test
    fun empty_state_is_hidden_while_the_pet_load_is_in_flight() {
        setScreen(isLoading = true)

        composeRule.onNodeWithTag("pets_empty_state").assertDoesNotExist()
    }
}
