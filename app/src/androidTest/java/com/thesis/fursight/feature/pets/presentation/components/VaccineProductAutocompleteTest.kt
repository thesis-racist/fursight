package com.thesis.fursight.feature.pets.presentation.components

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import com.thesis.fursight.core.ui.theme.AppTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class VaccineProductAutocompleteTest {
    @get:Rule val composeRule = createComposeRule()

    @Test fun typingFiltersSuggestionsAndSelectingFillsField() {
        val value = mutableStateOf("")
        composeRule.setContent {
            AppTheme { VaccineProductAutocomplete(value.value, "Rabies", { value.value = it }) }
        }
        composeRule.onNodeWithTag("vaccine_product").performTextInput("Nobi")
        composeRule.onNodeWithText("Rabisin").assertDoesNotExist()
        composeRule.onNodeWithText("Nobivac 1-Rabies").performClick()
        composeRule.runOnIdle { assertEquals("Nobivac 1-Rabies", value.value) }
    }

    @Test fun unlistedProductCanBeKeptAndEdited() {
        val value = mutableStateOf("")
        composeRule.setContent {
            AppTheme { VaccineProductAutocomplete(value.value, "Rabies", { value.value = it }) }
        }
        composeRule.onNodeWithTag("vaccine_product").performTextInput("Card product")
        composeRule.onNodeWithText("Use “Card product” as entered").performClick()
        composeRule.runOnIdle { assertEquals("Card product", value.value) }
        composeRule.onNodeWithTag("vaccine_product").performTextReplacement("Rabi")
        composeRule.onNodeWithText("Rabisin").performClick()
        composeRule.runOnIdle { assertEquals("Rabisin", value.value) }
    }
}
