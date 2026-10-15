package com.thesis.fursight.feature.pets.presentation.components

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class BreedFieldValueSyncTest {

    @Test
    fun `should preserve in-progress typing when external text matches`() {
        val current = TextFieldValue(text = "Gold", selection = TextRange(4))

        assertSame(current, syncBreedFieldValue(current, "Gold"))
    }

    @Test
    fun `should move selection to the end after suggestion selection`() {
        val current = TextFieldValue(text = "Gold", selection = TextRange(4))

        val next = syncBreedFieldValue(current, "Golden Retriever")

        assertEquals("Golden Retriever", next.text)
        assertEquals(TextRange("Golden Retriever".length), next.selection)
    }

    @Test
    fun `should reset selection when external text is cleared`() {
        val current = TextFieldValue(
            text = "Golden Retriever",
            selection = TextRange("Golden Retriever".length)
        )

        val next = syncBreedFieldValue(current, "")

        assertEquals("", next.text)
        assertEquals(TextRange.Zero, next.selection)
    }
}