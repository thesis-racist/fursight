package com.thesis.fursight.feature.dashboard.presentation.state

import com.thesis.fursight.core.model.LogEntry
import com.thesis.fursight.core.model.LogType
import java.time.LocalDate

internal enum class PetLogSection(val label: String) {
    ALL("All"),
    DAILY("Daily care"),
    MEDICAL("Medical")
}

internal enum class PetLogDateWindow(val label: String, val days: Long?) {
    ANY("Any time", null),
    WEEK("Past 7 days", 7),
    MONTH("Past 30 days", 30)
}

internal fun filterPetLogs(
    logs: List<LogEntry>,
    section: PetLogSection,
    query: String,
    dateWindow: PetLogDateWindow,
    type: LogType?,
    today: LocalDate
): List<LogEntry> {
    val search = query.trim()
    val firstDate = dateWindow.days?.let { today.minusDays(it - 1) }
    return logs.asSequence()
        .filter { log ->
            when (section) {
                PetLogSection.ALL -> true
                PetLogSection.DAILY -> log.type in setOf(
                    LogType.APPETITE, LogType.STOOL, LogType.ENERGY, LogType.WEIGHT, LogType.NOTES
                )
                PetLogSection.MEDICAL -> log.type == LogType.VACCINE || log.type == LogType.DEWORM
            }
        }
        .filter { type == null || it.type == type }
        .filter { firstDate == null || !it.date.isBefore(firstDate) }
        .filter {
            search.isEmpty() || it.note.contains(search, ignoreCase = true) ||
                it.type.name.contains(search, ignoreCase = true) ||
                it.categoryCode?.contains(search, ignoreCase = true) == true
        }
        .sortedWith(
            compareByDescending<LogEntry> { it.date }
                .thenByDescending { it.createdAtMillis }
                .thenByDescending { it.id }
        )
        .toList()
}
