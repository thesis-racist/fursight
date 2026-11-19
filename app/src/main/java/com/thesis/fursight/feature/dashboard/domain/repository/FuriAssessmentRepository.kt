package com.thesis.fursight.feature.dashboard.domain.repository

import com.thesis.fursight.feature.dashboard.domain.model.FuriAssessment
import java.time.LocalDate

internal interface FuriAssessmentRepository {
    suspend fun assess(petId: String, today: LocalDate, automatic: Boolean = false): Result<FuriAssessment>
}

internal class FuriAssessmentLimitReached : Exception()
