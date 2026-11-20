package com.thesis.fursight.feature.dashboard.presentation.viewmodel

import com.thesis.fursight.core.model.LogEntry
import com.thesis.fursight.core.model.LogType
import com.thesis.fursight.core.model.Pet
import com.thesis.fursight.core.model.Species
import com.thesis.fursight.feature.dashboard.domain.model.FuriAssessment
import com.thesis.fursight.feature.dashboard.domain.model.FuriPetStatus
import com.thesis.fursight.feature.dashboard.domain.model.FuriIntervention
import com.thesis.fursight.feature.dashboard.domain.model.FuriInterventionPlan
import com.thesis.fursight.feature.dashboard.domain.repository.FuriAssessmentLimitReached
import com.thesis.fursight.feature.dashboard.domain.repository.FuriAssessmentRepository
import com.thesis.fursight.feature.dashboard.presentation.state.FuriAssessmentInput
import com.thesis.fursight.feature.dashboard.presentation.state.FuriAssessmentState
import com.thesis.fursight.test.MainDispatcherRule
import java.time.LocalDate
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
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

    @Test fun sameSnapshotIsReusedAndOnlyThePetWithANewCheckInIsReassessed() = runTest {
        val repository = FakeAssessmentRepository()
        val vm = FuriAssessmentViewModel(repository)
        vm.updateAutomaticInputs(listOf(kobe, leo))
        advanceUntilIdle()
        vm.updateAutomaticInputs(listOf(kobe, leo))
        advanceUntilIdle()
        val checkIn = LogEntry(
            "appetite", "kobe", kobe.today, LogType.APPETITE,
            categoryCode = "appetite_low", note = "", createdAtMillis = 0
        )
        vm.updateAutomaticInputs(listOf(kobe.copy(recentLogs = listOf(checkIn)), leo))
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

    @Test fun failedRefreshKeepsThePreviousObservationAndRetriesTheNewSnapshotOnce() = runTest {
        val repository = FakeAssessmentRepository(
            results = listOf(Result.success(monitoringAssessment), Result.failure(Exception()), Result.failure(Exception()))
        )
        val vm = FuriAssessmentViewModel(repository)
        vm.updateAutomaticInputs(listOf(kobe))
        advanceUntilIdle()

        val updated = kobe.copy(passportRevision = 1)
        assertEquals(
            FuriAssessmentState.Previous(monitoringAssessment),
            vm.assessments.value.getValue("kobe").displayFor(updated)
        )
        vm.updateAutomaticInputs(listOf(updated))
        advanceUntilIdle()

        val failed = vm.assessments.value.getValue("kobe").displayFor(updated) as FuriAssessmentState.Failed
        assertEquals(monitoringAssessment, failed.previous)
        assertEquals(listOf("kobe", "kobe", "kobe"), repository.automaticCalls)
    }

    @Test fun automaticRateLimitPausesTheQueueAndResumesWithoutAnotherScreenEvent() = runTest {
        val repository = FakeAssessmentRepository(results = listOf(Result.failure(FuriAssessmentLimitReached())))
        val vm = FuriAssessmentViewModel(repository)
        vm.updateAutomaticInputs(listOf(kobe, leo))
        advanceTimeBy(60_000L)
        runCurrent()

        assertEquals(listOf("kobe"), repository.automaticCalls)
        assertTrue((vm.assessments.value.getValue("kobe").state as FuriAssessmentState.Failed).rateLimited)
        advanceUntilIdle()

        assertEquals(listOf("kobe", "leo", "kobe"), repository.automaticCalls)
        assertEquals(FuriAssessmentState.Ready(monitoringAssessment), vm.assessments.value.getValue("kobe").state)
    }

    @Test fun structuredFallbackRetriesOnceAndIsReplacedByTheModelAssessment() = runTest {
        val fallback = monitoringAssessment.copy(isFallback = true)
        val repository = FakeAssessmentRepository(results = listOf(Result.success(fallback)))
        val vm = FuriAssessmentViewModel(repository)
        vm.updateAutomaticInputs(listOf(kobe))
        advanceUntilIdle()
        vm.updateAutomaticInputs(listOf(kobe))
        advanceUntilIdle()

        assertEquals(listOf("kobe", "kobe"), repository.automaticCalls)
        assertEquals(FuriAssessmentState.Ready(monitoringAssessment), vm.assessments.value.getValue("kobe").state)
    }

    @Test fun automaticReviewRunsAfterAnOlderManualReviewCompletes() = runTest {
        val pending = CompletableDeferred<Unit>()
        val oldAssessment = monitoringAssessment.copy(status = FuriPetStatus.URGENT)
        val repository = FakeAssessmentRepository(pending, results = listOf(Result.success(oldAssessment)))
        val vm = FuriAssessmentViewModel(repository)
        vm.assess(kobe)
        runCurrent()
        val checkIn = LogEntry(
            "appetite", "kobe", kobe.today, LogType.APPETITE,
            categoryCode = "appetite_normal", note = "", createdAtMillis = 1
        )
        val updated = kobe.copy(recentLogs = listOf(checkIn))
        vm.updateAutomaticInputs(listOf(updated))
        advanceUntilIdle()
        assertTrue(repository.automaticCalls.isEmpty())

        pending.complete(Unit)
        runCurrent()
        assertEquals(FuriAssessmentState.Previous(oldAssessment), vm.assessments.value.getValue("kobe").displayFor(updated))
        advanceUntilIdle()

        assertEquals(listOf("kobe"), repository.automaticCalls)
        assertEquals(
            FuriAssessmentState.Ready(monitoringAssessment),
            vm.assessments.value.getValue("kobe").displayFor(updated)
        )
    }

    @Test fun changedCarePlanTriggersAnotherReview() = runTest {
        val repository = FakeAssessmentRepository()
        val vm = FuriAssessmentViewModel(repository)
        vm.updateAutomaticInputs(listOf(kobe))
        advanceUntilIdle()
        val plan = FuriIntervention("plan", FuriInterventionPlan("kobe", "Watch energy.", kobe.today, null), null)
        vm.updateAutomaticInputs(listOf(kobe.copy(trackedPlan = plan)))
        advanceUntilIdle()
        assertEquals(listOf("kobe", "kobe"), repository.automaticCalls)
    }

    private fun input(id: String) = FuriAssessmentInput(
        Pet(id, Species.DOG, id, "Beagle", "Male", 0),
        LocalDate.of(2026, 11, 18),
        recentLogs = emptyList(),
        upcomingCare = emptyList()
    )

    private class FakeAssessmentRepository(
        private val pending: CompletableDeferred<Unit>? = null,
        results: List<Result<FuriAssessment>> = emptyList()
    ) : FuriAssessmentRepository {
        val automaticCalls = mutableListOf<String>()
        private val responses = ArrayDeque(results)

        override suspend fun assess(petId: String, today: LocalDate, automatic: Boolean): Result<FuriAssessment> {
            if (automatic) automaticCalls += petId
            pending?.await()
            return responses.removeFirstOrNull() ?: Result.success(monitoringAssessment)
        }
    }

    private companion object {
        val monitoringAssessment = FuriAssessment(FuriPetStatus.FOR_MONITORING, "Lower appetite.", "Log appetite.")
    }
}
