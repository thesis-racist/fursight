package com.thesis.fursight.feature.pets.presentation.components

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.thesis.fursight.core.ui.theme.AppTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class BreedAutocompleteTest {
    @get:Rule val composeRule = createComposeRule()

    private val options = listOf(
        "Bengal",
        "Persian",
        "Scottish Fold",
        "Siamese",
        "Siberian",
        "Singapura"
    )

    @Test
    fun test_breed_field_shows_suggestions_when_selected() {
        composeRule.setContent {
            AppTheme {
                var breed by remember { mutableStateOf("") }
                BreedAutocomplete(
                    label = "Breed",
                    value = breed,
                    options = options,
                    onValueChange = { breed = it }
                )
            }
        }

        composeRule.onNodeWithText("Siamese").assertDoesNotExist()

        composeRule.onNodeWithText("Breed").performClick()

        composeRule.onNodeWithText("Siamese").assertIsDisplayed()
        composeRule.onNodeWithText("Bengal").assertIsDisplayed()

        composeRule.onNodeWithText("Breed").performTextInput("Si")

        composeRule.onNodeWithText("Siamese").assertIsDisplayed()
        composeRule.onNodeWithText("Siberian").assertIsDisplayed()
        composeRule.onNodeWithText("Singapura").assertIsDisplayed()
        composeRule.onNodeWithText("Bengal").assertDoesNotExist()
        composeRule.onNodeWithText("Persian").assertDoesNotExist()
    }

    @Test
    fun test_tapping_a_suggestion_fills_the_breed_field() {
        composeRule.setContent {
            AppTheme {
                var breed by remember { mutableStateOf("") }
                BreedAutocomplete(
                    label = "Breed",
                    value = breed,
                    options = options,
                    onValueChange = { breed = it }
                )
            }
        }

        composeRule.onNodeWithText("Breed").performTextInput("Si")
        composeRule.onNodeWithText("Siamese").performClick()

        composeRule.onNodeWithText("Siamese").assertExists()
    }

    @Test
    fun test_free_text_breed_without_matches_is_kept() {
        var entered = ""
        composeRule.setContent {
            AppTheme {
                var breed by remember { mutableStateOf("") }
                BreedAutocomplete(
                    label = "Breed",
                    value = breed,
                    options = options,
                    onValueChange = {
                        breed = it
                        entered = it
                    }
                )
            }
        }

        composeRule.onNodeWithText("Breed").performTextInput("Custom Mix")

        composeRule.runOnIdle { assertEquals("Custom Mix", entered) }
        composeRule.onNodeWithText("Bengal").assertDoesNotExist()
    }

    @Test
    fun test_typing_after_suggestion_selection_appends_at_the_end() {
        var entered = ""
        composeRule.setContent {
            AppTheme {
                var breed by remember { mutableStateOf("") }
                BreedAutocomplete(
                    label = "Breed",
                    value = breed,
                    options = options + "Golden Retriever",
                    onValueChange = {
                        breed = it
                        entered = it
                    }
                )
            }
        }

        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithText("Breed").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Breed").performTextInput("Gold")
        composeRule.onNodeWithText("Golden Retriever").performClick()
        composeRule.onNodeWithText("Breed").performTextInput("!")

        composeRule.runOnIdle { assertEquals("Golden Retriever!", entered) }
    }
}