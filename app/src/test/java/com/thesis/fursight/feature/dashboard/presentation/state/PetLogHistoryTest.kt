package com.thesis.fursight.feature.dashboard.presentation.state

import com.thesis.fursight.test.testLog
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Test

class PetLogHistoryTest {
    @Test
    fun `recent history is bounded and older updates remain reachable`() {
        val newestFirst = (0..14).map { index ->
            testLog(id = "log-$index", date = LocalDate.of(2026, 10, 1).minusDays(index.toLong()))
        }

        val first = historyPage(newestFirst, null, INITIAL_HISTORY_COUNT)
        val expanded = historyPage(newestFirst, null, INITIAL_HISTORY_COUNT + HISTORY_PAGE_SIZE)

        assertEquals((0..5).map { "log-$it" }, first.logs.map { it.id })
        assertEquals(9, first.remainingCount)
        assertEquals(newestFirst.map { it.id }, expanded.logs.map { it.id })
        assertEquals(0, expanded.remainingCount)
    }

    @Test
    fun `month browse finds an older record without traversing recent entries`() {
        val logs = listOf(
            testLog(id = "oct-2", date = LocalDate.of(2026, 10, 2)),
            testLog(id = "oct-1", date = LocalDate.of(2026, 10, 1)),
            testLog(id = "aug", date = LocalDate.of(2026, 8, 14))
        )

        assertEquals(
            listOf(PetLogMonth(YearMonth.of(2026, 10), 2), PetLogMonth(YearMonth.of(2026, 8), 1)),
            logMonths(logs)
        )
        assertEquals(listOf("aug"), historyPage(logs, YearMonth.of(2026, 8), 6).logs.map { it.id })
    }
}
