package com.thesis.fursight.feature.calendar.presentation.viewmodel

import com.thesis.fursight.feature.calendar.domain.model.CalendarCareDraft
import com.thesis.fursight.feature.calendar.domain.repository.CalendarCareRepository
import com.thesis.fursight.test.MainDispatcherRule
import java.time.LocalDate
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CalendarCareViewModelTest {
    @get:Rule val dispatcherRule = MainDispatcherRule()
    private val draft = CalendarCareDraft("pet-1", "Vet follow-up", LocalDate.now().plusDays(3),
        "Ask about diet", true)

    @Test
    fun `successful schedule refreshes parent and clears saving state`() = runTest {
        val repository = FakeCalendarRepository()
        val viewModel = CalendarCareViewModel(repository)
        var callbacks = 0

        viewModel.schedule(draft) { callbacks++ }
        advanceUntilIdle()

        assertEquals(draft, repository.saved)
        assertEquals(1, callbacks)
        assertFalse(viewModel.isSaving.value)
        assertEquals(null, viewModel.errorMessage.value)
    }

    @Test
    fun `failed schedule keeps form open and shows safe error`() = runTest {
        val repository = FakeCalendarRepository(shouldFail = true)
        val viewModel = CalendarCareViewModel(repository)
        var callbacks = 0

        viewModel.schedule(draft) { callbacks++ }
        advanceUntilIdle()

        assertEquals(0, callbacks)
        assertFalse(viewModel.isSaving.value)
        assertTrue(viewModel.errorMessage.value?.contains("Could not save") == true)
    }
}

private class FakeCalendarRepository(private val shouldFail: Boolean = false) : CalendarCareRepository {
    var saved: CalendarCareDraft? = null
    override suspend fun scheduleCare(draft: CalendarCareDraft): Result<Unit> {
        if (shouldFail) return Result.failure(IllegalStateException("private backend error"))
        saved = draft
        return Result.success(Unit)
    }
}
