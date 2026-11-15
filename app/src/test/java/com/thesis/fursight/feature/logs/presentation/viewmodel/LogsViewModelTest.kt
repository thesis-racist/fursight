package com.thesis.fursight.feature.logs.presentation.viewmodel

import com.thesis.fursight.core.model.LogDraft
import com.thesis.fursight.core.model.LogEntry
import com.thesis.fursight.core.model.LogType
import com.thesis.fursight.feature.logs.domain.repository.LogRepository
import com.thesis.fursight.test.MainDispatcherRule
import com.thesis.fursight.test.testLog
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class LogsViewModelTest {
    @get:Rule
    val mainDispatcherRule =
        MainDispatcherRule()

    private val logFlow =
        MutableStateFlow<List<LogEntry>>(
            emptyList()
        )

    private val repository =
        mockk<LogRepository> {
            every { logs } returns logFlow
            every { clearLogs() } returns Unit
        }

    private val draft =
        LogDraft(
            petId = "pet-1",
            date = LocalDate.of(2026, 7, 16),
            type = LogType.NOTES,
            note = "Checkup"
        )

    @Test
    fun `should expose repository logs`() {
        val log = testLog()
        logFlow.value = listOf(log)

        val viewModel =
            LogsViewModel(repository)

        assertEquals(
            listOf(log),
            viewModel.logs.value
        )
    }

    @Test
    fun `should load logs and finish loading`() =
        runTest {
            coEvery {
                repository.loadLogs()
            } returns Result.success(
                listOf(testLog())
            )
            val viewModel =
                LogsViewModel(repository)

            viewModel.loadLogs()
            advanceUntilIdle()

            coVerify(exactly = 1) {
                repository.loadLogs()
            }
            assertFalse(
                viewModel.isLoading.value
            )
            assertNull(
                viewModel.errorMessage.value
            )
        }

    @Test
    fun `should expose initial list loading before first load`() =
        runTest {
            val viewModel =
                LogsViewModel(repository)

            assertTrue(viewModel.isListLoading.value)
            assertFalse(viewModel.isSaving.value)
        }

    @Test
    fun `should keep save operations off the list loading flag`() =
        runTest {
            coEvery {
                repository.loadLogs()
            } returns Result.success(emptyList())
            coEvery {
                repository.addLog(draft)
            } returns Result.success(testLog())
            val viewModel =
                LogsViewModel(repository)

            viewModel.loadLogs()
            advanceUntilIdle()

            viewModel.addLog(draft)
            advanceUntilIdle()

            assertFalse(viewModel.isListLoading.value)
            assertFalse(viewModel.isSaving.value)
            assertNull(viewModel.errorMessage.value)
        }


    @Test
    fun `should expose and clear a safe load error`() =
        runTest {
            coEvery {
                repository.loadLogs()
            } returns Result.failure(
                IllegalStateException(
                    "raw provider failure"
                )
            )
            val viewModel =
                LogsViewModel(repository)

            viewModel.loadLogs()
            advanceUntilIdle()

            assertEquals(
                "Could not load pet logs. " +
                    "Please check your connection.",
                viewModel.errorMessage.value
            )

            viewModel.clearErrorMessage()
            assertNull(
                viewModel.errorMessage.value
            )
        }

    @Test
    fun `should run the add callback only after success`() =
        runTest {
            coEvery {
                repository.addLog(draft)
            } returns Result.success(testLog())
            val viewModel =
                LogsViewModel(repository)
            var callbackCount = 0

            viewModel.addLog(draft) {
                callbackCount += 1
            }
            advanceUntilIdle()

            assertEquals(1, callbackCount)
            assertNull(
                viewModel.errorMessage.value
            )
        }

    @Test
    fun `should keep the add callback closed after failure`() =
        runTest {
            coEvery {
                repository.addLog(draft)
            } returns Result.failure(
                IllegalStateException("offline")
            )
            val viewModel =
                LogsViewModel(repository)
            var callbackCount = 0

            viewModel.addLog(draft) {
                callbackCount += 1
            }
            advanceUntilIdle()

            assertEquals(0, callbackCount)
            assertEquals(
                "Could not save this pet log.",
                viewModel.errorMessage.value
            )
        }

    @Test
    fun `should save every daily check in one batch`() =
        runTest {
            val drafts = listOf("first", "second", "third").map { draft.copy(note = it) }
            drafts.forEach { coEvery { repository.addLog(it) } returns Result.success(testLog()) }
            val viewModel = LogsViewModel(repository)
            var saved = -1

            viewModel.addLogs(drafts) { saved = it }
            advanceUntilIdle()

            assertEquals(3, saved)
            drafts.forEach { coVerify(exactly = 1) { repository.addLog(it) } }
            assertFalse(viewModel.isSaving.value)
            assertNull(viewModel.errorMessage.value)
        }

    @Test
    fun `should stop a batch at the first failure and report what was saved`() =
        runTest {
            val first = draft.copy(note = "first")
            val second = draft.copy(note = "second")
            val third = draft.copy(note = "third")
            coEvery { repository.addLog(first) } returns Result.success(testLog())
            coEvery { repository.addLog(second) } returns Result.failure(IllegalStateException("offline"))
            val viewModel = LogsViewModel(repository)
            var saved = -1

            viewModel.addLogs(listOf(first, second, third)) { saved = it }
            advanceUntilIdle()

            assertEquals(1, saved)
            coVerify(exactly = 0) { repository.addLog(third) }
            assertEquals("Saved 1 of 3 checks. Please try the rest again.", viewModel.errorMessage.value)
        }

    @Test
    fun `should delegate update and delete`() =
        runTest {
            val log = testLog()
            coEvery {
                repository.updateLog(log)
            } returns Result.success(log)
            coEvery {
                repository.deleteLog(log.id)
            } returns Result.success(Unit)
            val viewModel =
                LogsViewModel(repository)

            viewModel.updateLog(log)
            advanceUntilIdle()

            viewModel.deleteLog(log.id)
            advanceUntilIdle()

            coVerify(exactly = 1) {
                repository.updateLog(log)
            }
            coVerify(exactly = 1) {
                repository.deleteLog(log.id)
            }
        }

    @Test
    fun `should reset to list loading on sign out`() {
        val viewModel =
            LogsViewModel(repository)

        viewModel.clearLogs()

        verify(exactly = 1) {
            repository.clearLogs()
        }
        assertNull(
            viewModel.errorMessage.value
        )
        assertTrue(
            viewModel.isListLoading.value
        )
        assertFalse(
            viewModel.isSaving.value
        )
    }
}
