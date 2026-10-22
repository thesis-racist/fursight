package com.thesis.fursight.core.model

import com.thesis.fursight.core.ui.logging.quicklog.PetEmotion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.time.LocalDate

class LogDraftTest {
    private val date =
        LocalDate.of(2026, 7, 16)

    @Test
    fun `should accept a structured appetite log`() {
        val draft = LogDraft(
            petId = "pet-1",
            date = date,
            type = LogType.APPETITE,
            categoryCode = "GOOD",
            numericValue = 4.0,
            note = "Good (4/5)"
        )

        assertEquals("GOOD", draft.categoryCode)
        assertEquals(4.0, draft.numericValue)
    }

    @Test
    fun `should reject an appetite score mismatch`() {
        assertThrows(
            IllegalArgumentException::class.java
        ) {
            LogDraft(
                petId = "pet-1",
                date = date,
                type = LogType.APPETITE,
                categoryCode = "GOOD",
                numericValue = 2.0
            )
        }
    }

    @Test
    fun `should reject an invalid energy category`() {
        assertThrows(
            IllegalArgumentException::class.java
        ) {
            LogDraft(
                petId = "pet-1",
                date = date,
                type = LogType.ENERGY,
                categoryCode = "TIRED"
            )
        }
    }

    @Test
    fun `should accept the energetic energy category`() {
        val draft = LogDraft(
            petId = "pet-1",
            date = date,
            type = LogType.ENERGY,
            categoryCode = "ENERGETIC",
            note = "🤩 Energetic (dog)"
        )

        assertEquals("ENERGETIC", draft.categoryCode)
    }

    @Test
    fun `should accept every mood offered in the quick log picker`() {
        PetEmotion.entries.forEach { emotion ->
            LogDraft(
                petId = "pet-1",
                date = date,
                type = LogType.ENERGY,
                categoryCode = emotion.name
            )
        }
    }

    @Test
    fun `should accept a positive kilogram weight`() {
        val draft = LogDraft(
            petId = "pet-1",
            date = date,
            type = LogType.WEIGHT,
            numericValue = 8.7,
            unit = LogDraft.WEIGHT_UNIT,
            note = "8.7 kg"
        )

        assertEquals(8.7, draft.numericValue)
        assertEquals("kg", draft.unit)
    }

    @Test
    fun `should reject a nonpositive weight`() {
        assertThrows(
            IllegalArgumentException::class.java
        ) {
            LogDraft(
                petId = "pet-1",
                date = date,
                type = LogType.WEIGHT,
                numericValue = 0.0,
                unit = LogDraft.WEIGHT_UNIT
            )
        }
    }

    @Test
    fun `should reject structured fields for notes`() {
        assertThrows(
            IllegalArgumentException::class.java
        ) {
            LogDraft(
                petId = "pet-1",
                date = date,
                type = LogType.NOTES,
                categoryCode = "OTHER"
            )
        }
    }

    @Test
    fun `should reject notes longer than the database limit`() {
        assertThrows(
            IllegalArgumentException::class.java
        ) {
            LogDraft(
                petId = "pet-1",
                date = date,
                type = LogType.NOTES,
                note = "x".repeat(
                    LogDraft.MAX_NOTE_LENGTH + 1
                )
            )
        }
    }
}
