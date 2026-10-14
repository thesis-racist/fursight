package com.thesis.fursight.feature.chatbot.presentation.components

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ShouldShowSuggestedPromptsTest {

    @Test
    fun `should hide suggestions when the AI quick suggestions toggle is off`() {
        assertFalse(
            shouldShowSuggestedPrompts(
                aiSuggestionsEnabled = false,
                hasSubmittedMessage = false,
                inputBlank = true
            )
        )
    }

    @Test
    fun `should show suggestions when toggle is on and nothing has been typed or sent`() {
        assertTrue(
            shouldShowSuggestedPrompts(
                aiSuggestionsEnabled = true,
                hasSubmittedMessage = false,
                inputBlank = true
            )
        )
    }

    @Test
    fun `should hide suggestions after a message was submitted`() {
        assertFalse(
            shouldShowSuggestedPrompts(
                aiSuggestionsEnabled = true,
                hasSubmittedMessage = true,
                inputBlank = true
            )
        )
    }

    @Test
    fun `should hide suggestions while the user has typed input`() {
        assertFalse(
            shouldShowSuggestedPrompts(
                aiSuggestionsEnabled = true,
                hasSubmittedMessage = false,
                inputBlank = false
            )
        )
    }
}
