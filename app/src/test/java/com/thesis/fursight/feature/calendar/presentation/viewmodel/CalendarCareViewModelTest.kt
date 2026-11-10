package com.thesis.fursight.feature.calendar.presentation.viewmodel

import com.thesis.fursight.feature.calendar.domain.model.CalendarCareDraft
import com.thesis.fursight.feature.calendar.domain.model.CalendarCareEdit
import com.thesis.fursight.feature.calendar.domain.repository.CalendarCareRepository
import com.thesis.fursight.test.MainDispatcherRule
import java.time.LocalDate
import java.time.LocalTime
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CalendarCareViewModelTest {
    @get:Rule val dispatcherRule = MainDispatcherRule()
    private val draft = CalendarCareDraft("pet-1", "Vet follow-up", LocalDate.now().plusDays(3),
        "Ask about diet", true)
    private val edit = CalendarCareEdit("care-1", "Vet visit", LocalDate.now().plusDays(5), LocalTime.of(14, 30))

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

    @Test
    fun `editing a care date saves the new date and refreshes`() = runTest {
        val repository = FakeCalendarRepository()
        val viewModel = CalendarCareViewModel(repository)
        var callbacks = 0

        viewModel.update(edit) { callbacks++ }
        advanceUntilIdle()

        assertEquals(edit, repository.edited)
        assertEquals(1, callbacks)
    }

    @Test
    fun `removing a care date passes its record type and refreshes`() = runTest {
        val repository = FakeCalendarRepository()
        val viewModel = CalendarCareViewModel(repository)
        var callbacks = 0

        viewModel.remove("care-1", "VACCINATION") { callbacks++ }
        advanceUntilIdle()

        assertEquals("care-1" to "VACCINATION", repository.removed)
        assertEquals(1, callbacks)
    }

    @Test
    fun `a failed removal keeps the dialog open with a safe message`() = runTest {
        val viewModel = CalendarCareViewModel(FakeCalendarRepository(shouldFail = true))
        var callbacks = 0

        viewModel.remove("care-1", "OTHER") { callbacks++ }
        advanceUntilIdle()

        assertEquals(0, callbacks)
        assertEquals("Could not remove this care date. Please try again.", viewModel.errorMessage.value)
    }

    @Test
    fun `an edit cannot move a date into the past or blank its title`() {
        val today = LocalDate.of(2026, 11, 11)
        assertThrows(IllegalArgumentException::class.java) {
            CalendarCareEdit("care-1", "Vet", today.minusDays(1), LocalTime.NOON, today)
        }
        assertThrows(IllegalArgumentException::class.java) {
            CalendarCareEdit("care-1", "  ", today, LocalTime.NOON, today)
        }
        CalendarCareEdit("care-1", null, today, LocalTime.NOON, today)
    }
}

private class FakeCalendarRepository(private val shouldFail: Boolean = false) : CalendarCareRepository {
    var saved: CalendarCareDraft? = null
    var edited: CalendarCareEdit? = null
    var removed: Pair<String, String>? = null

    override suspend fun scheduleCare(draft: CalendarCareDraft): Result<Unit> {
        if (shouldFail) return Result.failure(IllegalStateException("private backend error"))
        saved = draft
        return Result.success(Unit)
    }

    override suspend fun updateCareDate(edit: CalendarCareEdit): Result<Unit> {
        if (shouldFail) return Result.failure(IllegalStateException("private backend error"))
        edited = edit
        return Result.success(Unit)
    }

    override suspend fun removeCareDate(careId: String, recordType: String): Result<Unit> {
        if (shouldFail) return Result.failure(IllegalStateException("private backend error"))
        removed = careId to recordType
        return Result.success(Unit)
    }
}
