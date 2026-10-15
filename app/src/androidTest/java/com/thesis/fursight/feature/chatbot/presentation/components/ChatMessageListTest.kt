package com.thesis.fursight.feature.chatbot.presentation.components

import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.thesis.fursight.core.ui.theme.AppTheme
import com.thesis.fursight.feature.chatbot.domain.model.ChatFeedback
import com.thesis.fursight.feature.chatbot.domain.model.ChatMessage
import com.thesis.fursight.feature.chatbot.domain.model.ChatRole
import org.junit.Assert.assertEquals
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
                    onSuggestedPrompt = { },
                    onFeedback = { _, _ -> },
                    onCopied = { },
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

    @Test
    fun test_feedback_buttons_show_for_ai_and_report_taps() {
        val messages = listOf(
            ChatMessage(role = ChatRole.USER, text = "Hello"),
            ChatMessage(role = ChatRole.AI, text = "Hi there", id = "ai-1"),
        )
        var tapped: Pair<ChatMessage, ChatFeedback>? = null
        var copiedCount = 0
        composeRule.setContent {
            AppTheme {
                ChatMessageList(
                    listState = rememberLazyListState(),
                    pets = emptyList(),
                    selectedPetIds = emptySet(),
                    messages = messages,
                    isAiLoading = false,
                    showSuggestedPrompts = false,
                    onSuggestedPrompt = { },
                    onFeedback = { message, feedback -> tapped = message to feedback },
                    onCopied = { copiedCount += 1 },
                )
            }
        }

        composeRule.onNodeWithTag("ai_feedback_positive").assertIsDisplayed()
        composeRule.onNodeWithTag("ai_feedback_negative").assertIsDisplayed()
        composeRule.onNodeWithTag("ai_copy").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Mark response helpful").performClick()

        assertEquals(messages.last() to ChatFeedback.POSITIVE, tapped)
        assertEquals(0, copiedCount)

        composeRule.onNodeWithContentDescription("Copy response").performClick()

        assertEquals(1, copiedCount)
    }

    @Test
    fun test_copy_button_reports_ai_text() {
        var copied: String? = null
        composeRule.setContent {
            AppTheme {
                AiFeedbackRow(
                    feedback = null,
                    messageText = "Hi there",
                    onFeedback = { },
                    onCopy = { copied = it },
                )
            }
        }

        composeRule.onNodeWithTag("ai_copy").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Copy response").performClick()

        assertEquals("Hi there", copied)
    }
}
