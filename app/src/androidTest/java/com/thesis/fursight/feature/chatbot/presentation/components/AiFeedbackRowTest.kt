package com.thesis.fursight.feature.chatbot.presentation.components

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.thesis.fursight.core.ui.theme.AppTheme
import com.thesis.fursight.feature.chatbot.domain.model.ChatFeedback
import com.thesis.fursight.feature.chatbot.domain.model.FeedbackReason
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class AiFeedbackRowTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var savedReason: FeedbackReason? = null

    private fun setContent(initial: ChatFeedback? = null) {
        composeRule.setContent {
            AppTheme {
                var feedback by remember { mutableStateOf(initial) }
                var reason by remember { mutableStateOf<FeedbackReason?>(null) }
                AiFeedbackRow(
                    feedback = feedback,
                    messageText = "Advice",
                    onFeedback = { next -> feedback = if (feedback == next) null else next; reason = null },
                    onCopy = { },
                    reason = reason,
                    onReason = { picked -> reason = picked; savedReason = picked },
                )
            }
        }
    }

    @Test
    fun test_thumbs_up_thanks_the_owner_without_reasons() {
        setContent()

        composeRule.onNodeWithTag("ai_feedback_positive").performClick()

        composeRule.onNodeWithText("Thanks for the feedback").assertIsDisplayed()
        composeRule.onNodeWithTag("ai_feedback_reason_TOO_LONG").assertDoesNotExist()
    }

    @Test
    fun test_thumbs_down_asks_why_and_saves_the_reason() {
        setContent()

        composeRule.onNodeWithTag("ai_feedback_negative").performClick()
        composeRule.onNodeWithText("What went wrong?").assertIsDisplayed()
        composeRule.onNodeWithTag("ai_feedback_reason_TOO_LONG").performClick()

        assertEquals(FeedbackReason.TOO_LONG, savedReason)
        composeRule.onNodeWithText("Thanks, this helps Furi improve").assertIsDisplayed()
    }
}
