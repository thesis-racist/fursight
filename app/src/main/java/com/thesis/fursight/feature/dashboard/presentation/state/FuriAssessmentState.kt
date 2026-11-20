package com.thesis.fursight.feature.dashboard.presentation.state

import com.thesis.fursight.core.model.LogEntry
import com.thesis.fursight.core.model.Pet
import com.thesis.fursight.feature.dashboard.domain.model.FuriAssessment
import com.thesis.fursight.feature.dashboard.domain.model.FuriIntervention
import com.thesis.fursight.feature.dashboard.domain.model.UpcomingCare
import java.time.LocalDate

internal data class FuriAssessmentInput(
    val pet: Pet,
    val today: LocalDate,
    val recentLogs: List<LogEntry>,
    val upcomingCare: List<UpcomingCare>,
    val passportRevision: Int = 0,
    val trackedPlan: FuriIntervention? = null
)

internal sealed interface FuriAssessmentState {
    data object Loading : FuriAssessmentState
    data class Refreshing(val previous: FuriAssessment) : FuriAssessmentState
    data class Ready(val assessment: FuriAssessment) : FuriAssessmentState
    data class Previous(val assessment: FuriAssessment) : FuriAssessmentState
    data class Failed(
        val message: String,
        val rateLimited: Boolean = false,
        val previous: FuriAssessment? = null
    ) : FuriAssessmentState

    val isLoading: Boolean
        get() = this == Loading || this is Refreshing
}

internal data class PetAssessmentState(
    val input: FuriAssessmentInput,
    val state: FuriAssessmentState,
    val lastReady: FuriAssessment? = null
) {
    fun displayFor(currentInput: FuriAssessmentInput): FuriAssessmentState? =
        if (input == currentInput) state else lastReady?.let { FuriAssessmentState.Previous(it) }
}
