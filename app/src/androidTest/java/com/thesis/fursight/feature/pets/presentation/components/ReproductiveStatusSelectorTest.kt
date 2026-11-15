package com.thesis.fursight.feature.pets.presentation.components

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.thesis.fursight.core.model.ReproductiveStatus
import com.thesis.fursight.core.ui.theme.AppTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

class ReproductiveStatusSelectorTest {
    @get:Rule val composeRule = createComposeRule()

    @Test
    fun test_nothing_is_selected_until_the_user_chooses() {
        composeRule.setContent {
            AppTheme { ReproductiveStatusSelector(selected = null, onSelect = {}) }
        }

        ReproductiveStatus.entries.forEach { composeRule.onNodeWithText(it.label).assertIsNotSelected() }
    }

    @Test
    fun test_choosing_selects_one_option_and_tapping_again_clears_it() {
        var chosen by mutableStateOf<ReproductiveStatus?>(null)
        composeRule.setContent {
            AppTheme { ReproductiveStatusSelector(selected = chosen, onSelect = { chosen = it }) }
        }

        composeRule.onNodeWithText("Spayed").performClick()
        composeRule.onNodeWithText("Spayed").assertIsSelected()
        composeRule.onNodeWithText("Intact").performClick()
        composeRule.onNodeWithText("Intact").assertIsSelected()
        composeRule.onNodeWithText("Spayed").assertIsNotSelected()
        assertEquals(ReproductiveStatus.INTACT, chosen)
        composeRule.onNodeWithText("Intact").performClick()
        composeRule.runOnIdle { assertNull(chosen) }
    }

    @Test
    fun test_a_male_pet_cannot_be_spayed_and_a_female_cannot_be_neutered() {
        var sex by mutableStateOf("Male")
        composeRule.setContent {
            AppTheme { ReproductiveStatusSelector(selected = null, onSelect = {}, sex = sex) }
        }

        composeRule.onNodeWithText("Spayed").assertIsNotEnabled()
        composeRule.onNodeWithText("Neutered").assertIsEnabled()
        composeRule.onNodeWithText("Intact").assertIsEnabled()

        sex = "Female"
        composeRule.onNodeWithText("Spayed").assertIsEnabled()
        composeRule.onNodeWithText("Neutered").assertIsNotEnabled()
        composeRule.onNodeWithText("Intact").assertIsEnabled()
    }
}
