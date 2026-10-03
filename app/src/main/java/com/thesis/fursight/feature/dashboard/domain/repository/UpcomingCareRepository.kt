package com.thesis.fursight.feature.dashboard.domain.repository

import com.thesis.fursight.feature.dashboard.domain.model.UpcomingCare

interface UpcomingCareRepository {
    suspend fun loadUpcomingCare(): Result<List<UpcomingCare>>
}
