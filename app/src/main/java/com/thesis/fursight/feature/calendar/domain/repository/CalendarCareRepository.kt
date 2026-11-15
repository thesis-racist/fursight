package com.thesis.fursight.feature.calendar.domain.repository

import com.thesis.fursight.feature.calendar.domain.model.CalendarCareDraft
import com.thesis.fursight.feature.calendar.domain.model.CalendarCareEdit

interface CalendarCareRepository {
    suspend fun scheduleCare(draft: CalendarCareDraft): Result<Unit>

    suspend fun updateCareDate(edit: CalendarCareEdit): Result<Unit>

    /**
     * Takes a care date off the schedule. Care Passport records, and any record with files
     * attached, keep their history and only lose the date; a calendar-only entry is deleted.
     */
    suspend fun removeCareDate(careId: String, recordType: String): Result<Unit>
}
