package com.thesis.fursight.core.ui.logging.quicklog

import com.thesis.fursight.core.model.LogType
import com.thesis.fursight.test.testLog
import org.junit.Assert.assertEquals
import org.junit.Test

class OwnNoteTest {
    @Test
    fun `editing starts from the owner's words, not the generated label`() {
        assertEquals("Ate half", ownNote(testLog(note = "Low • Ate half")))
        assertEquals("", ownNote(testLog(note = "Good (4/5)")))
        assertEquals("", ownNote(testLog(type = LogType.WEIGHT, categoryCode = null, numericValue = 4.6, note = "4.6 kg")))
        assertEquals("after a walk", ownNote(testLog(type = LogType.WEIGHT, categoryCode = null,
            numericValue = 4.6, note = "4.6 kg • after a walk")))
    }
}
