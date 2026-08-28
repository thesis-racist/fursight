package com.thesis.fursight.feature.logs.data

import com.thesis.fursight.core.model.LogDraft
import com.thesis.fursight.core.model.LogType
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.LocalDate

class HealthLogRowTest {
    @Test
    fun `should map a database row to a log entry`() {
        val row = HealthLogRow(
            id = "log-1",
            userId = "user-1",
            petId = "pet-1",
            loggedOn = "2026-07-16",
            logType = "APPETITE",
            categoryCode = "NORMAL",
            numericValue = 3.0,
            unit = null,
            note = "Normal (3/5)",
            createdAt =
                "2026-07-16T08:30:00+08:00",
            updatedAt =
                "2026-07-16T08:30:00+08:00"
        )

        val log = row.toLogEntry()

        assertEquals("log-1", log.id)
        assertEquals(
            LocalDate.of(2026, 7, 16),
            log.date
        )
        assertEquals(LogType.APPETITE, log.type)
        assertEquals("NORMAL", log.categoryCode)
        assertEquals(3.0, log.numericValue)
        assertEquals(
            Instant.parse(
                "2026-07-16T00:30:00Z"
            ).toEpochMilli(),
            log.createdAtMillis
        )
    }

    @Test
    fun `should map and trim a log draft for insert`() {
        val row = LogDraft(
            petId = "pet-1",
            date = LocalDate.of(2026, 7, 16),
            type = LogType.WEIGHT,
            numericValue = 8.5,
            unit = "kg",
            note = "  8.5 kg  "
        ).toInsertRow(
            id = "log-1",
            userId = "user-1"
        )

        assertEquals("log-1", row.id)
        assertEquals("user-1", row.userId)
        assertEquals("pet-1", row.petId)
        assertEquals("2026-07-16", row.loggedOn)
        assertEquals("WEIGHT", row.logType)
        assertEquals(8.5, row.numericValue)
        assertEquals("kg", row.unit)
        assertEquals("8.5 kg", row.note)
    }
}
