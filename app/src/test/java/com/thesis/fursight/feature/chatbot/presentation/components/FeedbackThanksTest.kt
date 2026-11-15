package com.thesis.fursight.feature.chatbot.presentation.components

import com.thesis.fursight.feature.chatbot.domain.model.ChatFeedback
import com.thesis.fursight.feature.chatbot.domain.model.FeedbackReason
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FeedbackThanksTest {
    @Test
    fun `no rating shows no note`() {
        assertNull(feedbackThanks(null, null))
    }

    @Test
    fun `a thumbs-up thanks the owner`() {
        assertEquals("Thanks for the feedback", feedbackThanks(ChatFeedback.POSITIVE, null))
    }

    @Test
    fun `a thumbs-down asks why, then thanks once a reason is chosen`() {
        assertEquals("What went wrong?", feedbackThanks(ChatFeedback.NEGATIVE, null))
        assertEquals("Thanks, this helps Furi improve", feedbackThanks(ChatFeedback.NEGATIVE, FeedbackReason.TOO_LONG))
    }

    @Test
    fun `reasons have short owner-facing labels`() {
        assertEquals(
            listOf("Not accurate", "Not about my pet", "Too long", "Not helpful"),
            FeedbackReason.entries.map { it.label }
        )
    }
}
