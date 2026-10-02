package com.thesis.fursight.feature.dashboard.presentation.components

import com.thesis.fursight.core.model.LogType
import com.thesis.fursight.test.testLog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PetLogTimelineTextTest {
    @Test
    fun `stool and weight cards do not repeat their type`() {
        val stool = testLog(type = LogType.STOOL, categoryCode = "DIARRHEA", note = "Diarrhea")
        val weight = testLog(type = LogType.WEIGHT, categoryCode = null,
            numericValue = 23.0, note = "23.0 kg")

        assertEquals("Diarrhea", logHeadline(stool))
        assertNull(logNotePreview(stool))
        assertEquals("23.0 kg", logHeadline(weight))
        assertNull(logNotePreview(weight))
    }

    @Test
    fun `user context remains visible while generated note prefix is hidden`() {
        val log = testLog(type = LogType.STOOL, categoryCode = "DIARRHEA",
            note = "Diarrhea • Happened after changing food")

        assertEquals("Diarrhea", logHeadline(log))
        assertEquals("Happened after changing food", logNotePreview(log))
    }
}
