package com.thesis.fursight.feature.calendar.presentation.state

import com.thesis.fursight.core.model.LogEntry
import com.thesis.fursight.core.model.LogType
import java.time.LocalDate
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CalendarAgendaTest {
    private val today = LocalDate.now()

    @Test
    fun `care dates notes and logs share a day without leaking filtered pets`() {
        val logs = listOf(
            LogEntry("log-1", "pet-1", today, LogType.APPETITE, "NORMAL", 3.0, null,
                "Appetite normal", 100L),
            LogEntry("note-1", "pet-1", today, LogType.NOTES,
                note = "Ask vet about diet", createdAtMillis = 200L),
            LogEntry("other", "pet-2", today, LogType.NOTES,
                note = "Hidden note", createdAtMillis = 300L)
        )
        val care = listOf(CalendarCareItem("care-1", "pet-1", "Vaccine booster",
            "VACCINATION", today))

        val agenda = agendaForDate(today, setOf("pet-1"), logs, care)
        val markers = markersByDate(setOf("pet-1"), logs, care)

        assertEquals(listOf("Vaccine booster", "Ask vet about diet", "Appetite normal"),
            agenda.map { it.title })
        assertEquals(setOf(CalendarMarker.CARE, CalendarMarker.LOG, CalendarMarker.NOTE),
            markers[today])
        assertFalse(agenda.any { it.petId == "pet-2" })
        assertEquals("Health log", agenda.last().detail)
    }

    @Test
    fun `daily checks use the picker words, not raw codes`() {
        val logs = listOf(
            LogEntry("a", "pet-1", today, LogType.APPETITE, "VERY_GOOD", 5.0, null, "Very good", 300L),
            LogEntry("b", "pet-1", today, LogType.APPETITE, "GOOD", 4.0, null,
                "Very good • Finished the bowl", 200L),
            LogEntry("c", "pet-1", today, LogType.ENERGY, "JOY", null, null, "😄 Happy (dog)", 100L)
        )

        val agenda = agendaForDate(today, setOf("pet-1"), logs, emptyList())

        assertEquals(listOf("Appetite excellent", "Appetite very good", "Energy happy"),
            agenda.map { it.title })
        assertEquals("Health log", agenda[0].detail)
        assertEquals("Very good • Finished the bowl", agenda[1].detail)
    }

    @Test
    fun `care marker stays on the due date rather than record date`() {
        val due = today.plusDays(5)
        val care = listOf(CalendarCareItem("care-1", "pet-1", "Vet visit", "VET_VISIT", due))

        assertTrue(agendaForDate(today, setOf("pet-1"), emptyList(), care).isEmpty())
        assertEquals("Vet visit", agendaForDate(due, setOf("pet-1"), emptyList(), care).single().title)
        assertEquals(setOf(CalendarMarker.CARE),
            markersByDate(setOf("pet-1"), emptyList(), care)[due])
    }

    @Test
    fun `scheduled care appears before other logs in chosen time order`() {
        val earlier = CalendarCareItem("care-early", "pet-1", "Morning care", "OTHER",
            today, LocalTime.of(8, 30))
        val later = CalendarCareItem("care-late", "pet-1", "Evening care", "VET_VISIT",
            today, LocalTime.of(16, 0))

        val agenda = agendaForDate(today, setOf("pet-1"), emptyList(), listOf(later, earlier))

        assertEquals(listOf("Morning care", "Evening care"), agenda.map { it.title })
        assertEquals(listOf(LocalTime.of(8, 30), LocalTime.of(16, 0)),
            agenda.map { it.scheduledTime })
    }
}
