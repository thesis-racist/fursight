package com.thesis.fursight.feature.logs.data

import com.thesis.fursight.core.model.LogDraft
import com.thesis.fursight.core.model.LogType
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime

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
            type = LogType.VACCINE,
            note = "  Rabies given  ",
            medicalRecordId = "medical-1"
        ).toInsertRow(
            id = "log-1",
            userId = "user-1"
        )

        assertEquals("log-1", row.id)
        assertEquals("user-1", row.userId)
        assertEquals("pet-1", row.petId)
        assertEquals("2026-07-16", row.loggedOn)
        assertEquals("VACCINE", row.logType)
        assertEquals("Rabies given", row.note)
        assertEquals("medical-1", row.medicalRecordId)
    }

    @Test
    fun `should persist and restore a custom note time`() {
        val row = LogDraft(
            petId = "pet-1",
            date = LocalDate.of(2026, 7, 16),
            type = LogType.NOTES,
            note = "Ask the vet about diet",
            loggedAtTime = LocalTime.of(15, 30)
        ).toInsertRow(id = "log-2", userId = "user-1")

        assertEquals("15:30", row.loggedAtTime)
        val loaded = HealthLogRow(
            id = "log-2",
            userId = "user-1",
            petId = "pet-1",
            loggedOn = "2026-07-16",
            logType = "NOTES",
            note = "Ask the vet about diet",
            createdAt = "2026-07-16T08:30:00Z",
            updatedAt = "2026-07-16T08:30:00Z",
            loggedAtTime = row.loggedAtTime
        ).toLogEntry()

        assertEquals(LocalTime.of(15, 30), loaded.loggedAtTime)
    }
}
