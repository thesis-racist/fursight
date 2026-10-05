package com.thesis.fursight.feature.chatbot.presentation.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.thesis.fursight.core.ui.theme.AppTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class SuggestionChipRowTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val prompts = listOf("Summarise Bella's recent health logs", "Which vaccines does Bella need?")

    @Test
    fun test_suggestion_chips_are_displayed_when_enabled() {
        composeRule.setContent {
            AppTheme {
                SuggestionChipRow(prompts = prompts, onPromptSelected = {})
            }
        }

        composeRule.onNodeWithText("Suggested prompts").assertIsDisplayed()
        prompts.forEach { prompt ->
            composeRule.onNodeWithText(prompt).assertIsDisplayed()
        }
    }

    @Test
    fun test_selecting_a_chip_reports_the_prompt() {
        val selected = mutableListOf<String>()
        composeRule.setContent {
            AppTheme {
                SuggestionChipRow(prompts = prompts, onPromptSelected = selected::add)
            }
        }

        composeRule.onNodeWithText(prompts.first()).performClick()

        assertEquals(listOf(prompts.first()), selected)
    }

    @Test
    fun test_empty_prompt_list_renders_nothing() {
        composeRule.setContent {
            AppTheme {
                SuggestionChipRow(prompts = emptyList(), onPromptSelected = {})
            }
        }

        composeRule.onAllNodesWithText("Suggested prompts").assertCountEquals(0)
    }

    @Test
    fun test_chips_remain_visible_below_a_weighted_message_list() {
        composeRule.setContent {
            AppTheme {
                Column(modifier = Modifier.fillMaxSize()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    )
                    SuggestionChipRow(
                        prompts = prompts,
                        onPromptSelected = {}
                    )
                }
            }
        }

        composeRule.onNodeWithText("Suggested prompts").assertIsDisplayed()
        composeRule.onNodeWithText(prompts.first()).assertIsDisplayed()
    }
}