package com.thesis.fursight.feature.logs.data

import com.thesis.fursight.core.model.LogDraft
import com.thesis.fursight.core.model.LogType
import java.time.LocalDate
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HealthLogFollowUpMappingTest {
    @Test
    fun `new follow up carries the reviewed log id to the insert row`() {
        val draft = LogDraft(
            petId = "pet-1",
            date = LocalDate.of(2026, 9, 28),
            type = LogType.STOOL,
            categoryCode = "NORMAL",
            note = "Normal",
            respondsToLogId = "old-log"
        )

        val row = draft.toInsertRow(id = "new-log", userId = "user-1")

        assertEquals("old-log", row.respondsToLogId)
        assertTrue(Json.encodeToString(row).contains("\"responds_to_log_id\":\"old-log\""))
    }

    @Test
    fun `loaded follow up retains its link to the previous log`() {
        val row = HealthLogRow(
            id = "new-log",
            userId = "user-1",
            petId = "pet-1",
            loggedOn = "2026-09-28",
            logType = "STOOL",
            categoryCode = "NORMAL",
            note = "Normal",
            respondsToLogId = "old-log",
            createdAt = "2026-09-28T12:00:00Z",
            updatedAt = "2026-09-28T12:00:00Z"
        )

        assertEquals("old-log", row.toLogEntry().respondsToLogId)
    }
}
