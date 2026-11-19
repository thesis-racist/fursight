package com.thesis.fursight.feature.dashboard.presentation.state

import com.thesis.fursight.core.model.LogEntry
import com.thesis.fursight.core.model.Pet
import com.thesis.fursight.feature.dashboard.domain.model.FuriAssessment
import com.thesis.fursight.feature.dashboard.domain.model.UpcomingCare
import java.time.LocalDate

internal data class FuriAssessmentInput(
    val pet: Pet,
    val today: LocalDate,
    val recentLogs: List<LogEntry>,
    val upcomingCare: List<UpcomingCare>,
    val passportRevision: Int = 0
)

internal sealed interface FuriAssessmentState {
    data object Loading : FuriAssessmentState
    data class Ready(val assessment: FuriAssessment) : FuriAssessmentState
    data class Failed(val message: String, val rateLimited: Boolean = false) : FuriAssessmentState
}

internal data class PetAssessmentState(
    val input: FuriAssessmentInput,
    val state: FuriAssessmentState
)
