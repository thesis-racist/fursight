package com.thesis.fursight.feature.calendar.presentation.state

import com.thesis.fursight.core.model.LogEntry
import com.thesis.fursight.core.model.LogType
import com.thesis.fursight.core.ui.logging.dailyCheckLabel
import com.thesis.fursight.core.ui.logging.isSavedCheckLabel
import java.time.LocalDate
import java.time.LocalTime

internal enum class CalendarMarker { CARE, LOG, NOTE }

internal data class CalendarCareItem(
    val id: String,
    val petId: String,
    val title: String,
    val recordType: String,
    val dueOn: LocalDate,
    val dueTime: LocalTime? = null
)

internal data class CalendarAgendaItem(
    val id: String,
    val petId: String,
    val title: String,
    val detail: String,
    val marker: CalendarMarker,
    val sortTime: Long = 0L,
    val scheduledTime: LocalTime? = null
)

internal fun agendaForDate(
    date: LocalDate,
    visiblePetIds: Set<String>,
    logs: List<LogEntry>,
    care: List<CalendarCareItem>
): List<CalendarAgendaItem> {
    val due = care.asSequence().filter { it.dueOn == date && it.petId in visiblePetIds }
        .map { item ->
            CalendarAgendaItem(
                id = "care:${item.id}", petId = item.petId, title = item.title,
                detail = when (item.recordType) {
                    "VET_VISIT" -> "Vet visit"
                    "VACCINATION" -> "Vaccination"
                    "DEWORMING" -> "Deworming"
                    else -> "Care reminder"
                },
                marker = CalendarMarker.CARE,
                scheduledTime = item.dueTime
            )
        }
    val recorded = logs.asSequence().filter { it.date == date && it.petId in visiblePetIds }
        .map { log ->
            val isNote = log.type == LogType.NOTES
            val title = if (isNote) log.note.lineSequence().firstOrNull().orEmpty().ifBlank { "Note" }
                else log.type.displayTitle(log)
            val detail = log.note.trim().takeIf { it.isNotBlank() &&
                !it.equals(title, ignoreCase = true) &&
                !it.replace(":", "").equals(title, ignoreCase = true) &&
                !isSavedCheckLabel(log.type, log.categoryCode, it) }
            CalendarAgendaItem(
                id = "log:${log.id}", petId = log.petId,
                title = title,
                detail = if (isNote) "Note" else detail ?: "Health log",
                marker = if (isNote) CalendarMarker.NOTE else CalendarMarker.LOG,
                sortTime = log.createdAtMillis,
                scheduledTime = log.loggedAtTime
            )
        }
    val orderedCare = due.toList().sortedWith(
        compareBy<CalendarAgendaItem> { it.scheduledTime ?: LocalTime.MAX }.thenBy { it.title }
    )
    val orderedLogs = recorded.toList().sortedWith(
        compareByDescending<CalendarAgendaItem> { it.sortTime }.thenBy { it.id }
    )
    return orderedCare + orderedLogs
}

// Daily checks use the picker's own words ("Appetite excellent", "Energy happy"), never raw codes.
private fun LogType.displayTitle(log: LogEntry): String = when (this) {
    LogType.APPETITE, LogType.STOOL, LogType.ENERGY ->
        "${dailyCheckTitle()} ${dailyCheckLabel(this, log.categoryCode)?.lowercase() ?: "update"}"
    LogType.WEIGHT -> "Weight ${log.numericValue?.let { "· $it kg" } ?: "update"}"
    LogType.VACCINE -> "Vaccination logged"
    LogType.DEWORM -> "Deworming logged"
    LogType.NOTES -> "Note"
}

private fun LogType.dailyCheckTitle(): String = when (this) {
    LogType.APPETITE -> "Appetite"
    LogType.STOOL -> "Stool"
    else -> "Energy"
}

internal fun markersByDate(
    visiblePetIds: Set<String>,
    logs: List<LogEntry>,
    care: List<CalendarCareItem>
): Map<LocalDate, Set<CalendarMarker>> {
    val result = mutableMapOf<LocalDate, MutableSet<CalendarMarker>>()
    care.filter { it.petId in visiblePetIds }
        .forEach { result.getOrPut(it.dueOn) { mutableSetOf() }.add(CalendarMarker.CARE) }
    logs.filter { it.petId in visiblePetIds }
        .forEach { result.getOrPut(it.date) { mutableSetOf() }
            .add(if (it.type == LogType.NOTES) CalendarMarker.NOTE else CalendarMarker.LOG) }
    return result
}
