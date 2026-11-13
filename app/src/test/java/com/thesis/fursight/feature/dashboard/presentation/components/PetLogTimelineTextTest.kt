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

    @Test
    fun `old appetite rows hide the generated score of any level`() {
        listOf("Good (4/5)", "Very good (5/5)", "Normal (3/5)", "Very poor (1/5)").forEach { note ->
            val log = testLog(type = LogType.APPETITE, categoryCode = "GOOD", note = note)
            assertNull(note, logNotePreview(log))
        }
    }

    @Test
    fun `appetite rows saved before the rename do not show the old word as a note`() {
        val good = testLog(type = LogType.APPETITE, categoryCode = "GOOD", note = "Good")
        val veryGood = testLog(type = LogType.APPETITE, categoryCode = "VERY_GOOD", note = "Very good")

        assertEquals("Very good", logHeadline(good))
        assertNull(logNotePreview(good))
        assertEquals("Excellent", logHeadline(veryGood))
        assertNull(logNotePreview(veryGood))
    }

    @Test
    fun `new appetite rows show only the user's own note`() {
        val log = testLog(type = LogType.APPETITE, categoryCode = "LOW", note = "Low • Ate half")

        assertEquals("Low", logHeadline(log))
        assertEquals("Ate half", logNotePreview(log))
    }
}
