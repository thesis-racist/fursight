package com.thesis.fursight.feature.dashboard.presentation.state

import com.thesis.fursight.core.model.LogType
import com.thesis.fursight.test.testLog
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class PetLogFilterTest {
    private val today = LocalDate.of(2026, 9, 28)
    private val logs = listOf(
        testLog(id = "old-stool", petId = "pet", date = today.minusDays(40),
            type = LogType.STOOL, categoryCode = "DIARRHEA", note = "Loose stool"),
        testLog(id = "appetite", petId = "pet", date = today.minusDays(1),
            type = LogType.APPETITE, categoryCode = "NORMAL", note = "Eating normally"),
        testLog(id = "vaccine", petId = "pet", date = today,
            type = LogType.VACCINE, note = "Rabies vaccine")
    )

    @Test
    fun `all logs are sorted by care date newest first`() {
        val result = filterPetLogs(logs, PetLogSection.ALL, "", PetLogDateWindow.ANY, null, today)

        assertEquals(listOf("vaccine", "appetite", "old-stool"), result.map { it.id })
    }

    @Test
    fun `section search date and exact type narrow the timeline`() {
        assertEquals(
            listOf("appetite", "old-stool"),
            filterPetLogs(logs, PetLogSection.DAILY, "", PetLogDateWindow.ANY, null, today)
                .map { it.id }
        )
        assertEquals(
            listOf("vaccine"),
            filterPetLogs(logs, PetLogSection.MEDICAL, "rabies", PetLogDateWindow.WEEK,
                LogType.VACCINE, today).map { it.id }
        )
        assertEquals(
            emptyList<String>(),
            filterPetLogs(logs, PetLogSection.ALL, "diarrhea", PetLogDateWindow.MONTH,
                null, today).map { it.id }
        )
    }
}
