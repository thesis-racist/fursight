package com.thesis.fursight.feature.dashboard.domain.repository

import com.thesis.fursight.feature.dashboard.domain.model.UpcomingCare
import com.thesis.fursight.feature.dashboard.domain.model.CareFollowUpUpdate

interface UpcomingCareRepository {
    suspend fun loadUpcomingCare(): Result<List<UpcomingCare>>
    suspend fun recordFollowUp(update: CareFollowUpUpdate): Result<Unit>
}
