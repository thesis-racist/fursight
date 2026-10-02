package com.thesis.fursight.feature.calendar.domain.repository

import com.thesis.fursight.feature.calendar.domain.model.CalendarCareDraft

interface CalendarCareRepository {
    suspend fun scheduleCare(draft: CalendarCareDraft): Result<Unit>
}
