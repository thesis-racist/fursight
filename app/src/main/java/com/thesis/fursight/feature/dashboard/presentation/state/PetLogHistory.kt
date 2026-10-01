package com.thesis.fursight.feature.dashboard.presentation.state

import com.thesis.fursight.core.model.LogEntry
import java.time.YearMonth

internal const val INITIAL_HISTORY_COUNT = 6
internal const val HISTORY_PAGE_SIZE = 10

internal data class PetLogMonth(
    val month: YearMonth,
    val count: Int
)

internal data class PetLogHistoryPage(
    val logs: List<LogEntry>,
    val remainingCount: Int
)

internal fun logMonths(logs: List<LogEntry>): List<PetLogMonth> =
    logs.groupingBy { YearMonth.from(it.date) }
        .eachCount()
        .map { (month, count) -> PetLogMonth(month, count) }
        .sortedByDescending { it.month }

internal fun historyPage(
    logs: List<LogEntry>,
    month: YearMonth?,
    visibleCount: Int
): PetLogHistoryPage {
    val matching = if (month == null) logs else logs.filter { YearMonth.from(it.date) == month }
    val displayed = matching.take(visibleCount.coerceAtLeast(0))
    return PetLogHistoryPage(displayed, matching.size - displayed.size)
}
