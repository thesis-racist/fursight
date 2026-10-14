package com.thesis.fursight.feature.chatbot.presentation.components

import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.thesis.fursight.core.ui.theme.AppTheme
import org.junit.Rule
import org.junit.Test

class ChatMessageListTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun setContent(showSuggestions: Boolean) {
        composeRule.setContent {
            AppTheme {
                ChatMessageList(
                    listState = rememberLazyListState(),
                    pets = emptyList(),
                    selectedPetIds = emptySet(),
                    messages = emptyList(),
                    isAiLoading = false,
                    showSuggestedPrompts = showSuggestions,
                    onSuggestedPrompt = { }
                )
            }
        }
    }

    @Test
    fun test_suggested_prompts_are_shown_when_enabled() {
        setContent(showSuggestions = true)

        composeRule.onNodeWithText(suggestedQuestions(emptyList()).first())
            .assertIsDisplayed()
    }

    @Test
    fun test_suggested_prompts_are_hidden_when_disabled() {
        setContent(showSuggestions = false)

        suggestedQuestions(emptyList()).forEach { question ->
            composeRule.onNodeWithText(question).assertDoesNotExist()
        }
    }
}
