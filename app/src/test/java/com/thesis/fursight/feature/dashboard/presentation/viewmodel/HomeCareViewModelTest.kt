package com.thesis.fursight.feature.dashboard.presentation.viewmodel

import com.thesis.fursight.feature.dashboard.domain.model.CareFollowUpAction
import com.thesis.fursight.feature.dashboard.domain.model.CareFollowUpUpdate
import com.thesis.fursight.feature.dashboard.domain.model.UpcomingCare
import com.thesis.fursight.feature.dashboard.domain.repository.UpcomingCareRepository
import com.thesis.fursight.test.MainDispatcherRule
import java.time.LocalDate
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HomeCareViewModelTest {
    @get:Rule val dispatcherRule = MainDispatcherRule()

    private val today = LocalDate.of(2026, 10, 7)
    private val update = CareFollowUpUpdate(
        careId = "care-1",
        action = CareFollowUpAction.RESCHEDULED,
        outcome = "Clinic was closed",
        scheduledDueOn = today,
        loggedOn = today,
        nextDueOn = today.plusDays(2)
    )

    @Test
    fun `initial care load starts in loading state`() = runTest {
        val viewModel = HomeCareViewModel(FakeUpcomingCareRepository())

        assertTrue(viewModel.isLoading.value)
        assertFalse(viewModel.hasLoaded.value)
    }

    @Test
    fun `refresh latches loaded state`() = runTest {
        val viewModel = HomeCareViewModel(FakeUpcomingCareRepository())

        viewModel.refresh()
        advanceUntilIdle()

        assertFalse(viewModel.isLoading.value)
        assertTrue(viewModel.hasLoaded.value)
    }

    @Test
    fun `clearing care resets to loading for next sign in`() = runTest {
        val viewModel = HomeCareViewModel(FakeUpcomingCareRepository())
        advanceUntilIdle()

        viewModel.clearUpcomingCare()

        assertTrue(viewModel.items.value.isEmpty())
        assertTrue(viewModel.isLoading.value)
        assertFalse(viewModel.hasLoaded.value)
    }

    @Test
    fun `saving follow up refreshes care and notifies the log screen`() = runTest {
        val repository = FakeUpcomingCareRepository()
        val viewModel = HomeCareViewModel(repository)
        var savedCount = 0

        viewModel.recordFollowUp(update) { savedCount++ }
        advanceUntilIdle()

        assertEquals(update, repository.saved)
        assertEquals(1, repository.loadCount)
        assertEquals(1, savedCount)
        assertFalse(viewModel.isSavingFollowUp.value)
        assertNull(viewModel.followUpError.value)
    }

    @Test
    fun `failed follow up keeps the sheet open with a safe message`() = runTest {
        val repository = FakeUpcomingCareRepository(shouldFail = true)
        val viewModel = HomeCareViewModel(repository)
        var savedCount = 0

        viewModel.recordFollowUp(update) { savedCount++ }
        advanceUntilIdle()

        assertEquals(0, savedCount)
        assertEquals(0, repository.loadCount)
        assertFalse(viewModel.isSavingFollowUp.value)
        assertTrue(viewModel.followUpError.value?.contains("Could not save") == true)
    }
}

private class FakeUpcomingCareRepository(
    private val shouldFail: Boolean = false
) : UpcomingCareRepository {
    var saved: CareFollowUpUpdate? = null
    var loadCount = 0

    override suspend fun loadUpcomingCare(): Result<List<UpcomingCare>> {
        loadCount++
        return Result.success(emptyList())
    }

    override suspend fun recordFollowUp(update: CareFollowUpUpdate): Result<Unit> {
        if (shouldFail) return Result.failure(IllegalStateException("private backend error"))
        saved = update
        return Result.success(Unit)
    }
}
