package com.thesis.fursight.feature.logs.presentation.viewmodel

import com.thesis.fursight.core.model.LogType
import com.thesis.fursight.feature.logs.domain.repository.LogRepository
import com.thesis.fursight.test.MainDispatcherRule
import com.thesis.fursight.test.testLog
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class LogsViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val logFlow = MutableStateFlow(emptyList<com.thesis.fursight.core.model.LogEntry>())
    private val repository = mockk<LogRepository> {
        every { observeLogs() } returns logFlow
    }

    @Test
    fun `should expose repository logs`() {
        val log = testLog()
        logFlow.value = listOf(log)

        val viewModel = LogsViewModel(repository)

        assertEquals(listOf(log), viewModel.logs.value)
    }

    @Test
    fun `should delegate add log`() = runTest {
        coEvery { repository.addLog(any(), any(), any(), any(), any()) } returns Unit
        val viewModel = LogsViewModel(repository)
        val date = LocalDate.of(2026, 4, 5)

        viewModel.addLog("pet-1", date, LogType.NOTES, "Checkup", 900L)
        advanceUntilIdle()

        coVerify(exactly = 1) {
            repository.addLog("pet-1", date, LogType.NOTES, "Checkup", 900L)
        }
    }

    @Test
    fun `should delegate update and delete`() = runTest {
        val log = testLog()
        coEvery { repository.updateLog(log) } returns Unit
        coEvery { repository.deleteLog(log.id) } returns Unit
        val viewModel = LogsViewModel(repository)

        viewModel.updateLog(log)
        viewModel.deleteLog(log.id)
        advanceUntilIdle()

        coVerify(exactly = 1) { repository.updateLog(log) }
        coVerify(exactly = 1) { repository.deleteLog(log.id) }
    }
}
