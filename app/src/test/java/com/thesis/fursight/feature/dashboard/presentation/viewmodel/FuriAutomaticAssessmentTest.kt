package com.thesis.fursight.feature.dashboard.presentation.viewmodel

import com.thesis.fursight.core.model.Pet
import com.thesis.fursight.core.model.Species
import com.thesis.fursight.feature.dashboard.domain.model.FuriAssessment
import com.thesis.fursight.feature.dashboard.domain.model.FuriPetStatus
import com.thesis.fursight.feature.dashboard.domain.repository.FuriAssessmentRepository
import com.thesis.fursight.feature.dashboard.presentation.state.FuriAssessmentInput
import com.thesis.fursight.feature.dashboard.presentation.state.FuriAssessmentState
import com.thesis.fursight.test.MainDispatcherRule
import java.time.LocalDate
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class FuriAutomaticAssessmentTest {
    @get:Rule val dispatcherRule = MainDispatcherRule()

    private val kobe = input("kobe")
    private val leo = input("leo")

    @Test fun sameSnapshotIsReusedAndOnlyTheEditedPetIsReassessed() = runTest {
        val repository = FakeAssessmentRepository()
        val vm = FuriAssessmentViewModel(repository)
        vm.updateAutomaticInputs(listOf(kobe, leo))
        advanceUntilIdle()
        vm.updateAutomaticInputs(listOf(kobe, leo))
        advanceUntilIdle()
        vm.updateAutomaticInputs(listOf(kobe.copy(passportRevision = 1), leo))
        advanceUntilIdle()
        assertEquals(listOf("kobe", "leo", "kobe"), repository.automaticCalls)
    }

    @Test fun turningOffAutomaticAssessmentCancelsQueuedWorkAndDiscardsAnInFlightResult() = runTest {
        val pending = CompletableDeferred<Unit>()
        val repository = FakeAssessmentRepository(pending)
        val vm = FuriAssessmentViewModel(repository)
        vm.updateAutomaticInputs(listOf(kobe, leo))
        advanceUntilIdle()
        assertEquals(FuriAssessmentState.Loading, vm.assessments.value["kobe"]?.state)
        vm.updateAutomaticInputs(emptyList())
        pending.complete(Unit)
        advanceUntilIdle()
        assertEquals(listOf("kobe"), repository.automaticCalls)
        assertTrue(vm.assessments.value.isEmpty())
    }

    private fun input(id: String) = FuriAssessmentInput(
        Pet(id, Species.DOG, id, "Beagle", "Male", 0),
        LocalDate.of(2026, 11, 18),
        recentLogs = emptyList(),
        upcomingCare = emptyList()
    )

    private class FakeAssessmentRepository(
        private val pending: CompletableDeferred<Unit>? = null
    ) : FuriAssessmentRepository {
        val automaticCalls = mutableListOf<String>()

        override suspend fun assess(petId: String, today: LocalDate, automatic: Boolean): Result<FuriAssessment> {
            if (automatic) automaticCalls += petId
            pending?.await()
            return Result.success(FuriAssessment(FuriPetStatus.FOR_MONITORING, "Lower appetite.", "Log appetite."))
        }
    }
}
