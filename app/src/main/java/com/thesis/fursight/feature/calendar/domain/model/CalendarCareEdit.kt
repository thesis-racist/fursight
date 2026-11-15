package com.thesis.fursight.feature.calendar.domain.model

import java.time.LocalDate
import java.time.LocalTime

/**
 * Record types whose schedule lives on a Care Passport entry. Removing one of these dates in
 * the Calendar clears only the date: the passport record (a vaccine, or a checkup in the health
 * history) is kept, and its title is owned by the passport.
 */
internal val PASSPORT_RECORD_TYPES = setOf(
    "VACCINATION", "DEWORMING", "CHECKUP", "DIAGNOSIS", "PRESCRIPTION", "LAB_RESULT", "SURGERY"
)

/**
 * An edit to an existing scheduled care date. Changing the date is how a date is rescheduled.
 * [title] is null for Care Passport records, whose name is owned by the passport.
 */
data class CalendarCareEdit(
    val careId: String,
    val title: String?,
    val dueOn: LocalDate,
    val dueTime: LocalTime,
    val today: LocalDate = LocalDate.now()
) {
    init {
        require(careId.isNotBlank())
        require(title == null || title.trim().length in 1..200)
        require(!dueOn.isBefore(today))
    }
}
