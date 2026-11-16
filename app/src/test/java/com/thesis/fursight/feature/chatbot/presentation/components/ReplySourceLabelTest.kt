package com.thesis.fursight.feature.chatbot.presentation.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReplySourceLabelTest {
    @Test
    fun `a reply with a source names the book, section and page`() {
        assertEquals(
            "Source: Merck/Merial Manual for Pet Health - Digestive Disorders of Dogs, p. 312",
            replySourceLabel("Merck/Merial Manual for Pet Health - Digestive Disorders of Dogs, p. 312")
        )
    }

    @Test
    fun `extra spaces around the source are dropped`() {
        assertEquals("Source: Pet Health - Skin, p. 9", replySourceLabel("  Pet Health - Skin, p. 9  "))
    }

    @Test
    fun `a reply without a source shows no line`() {
        assertNull(replySourceLabel(null))
        assertNull(replySourceLabel(""))
        assertNull(replySourceLabel("   "))
    }
}
