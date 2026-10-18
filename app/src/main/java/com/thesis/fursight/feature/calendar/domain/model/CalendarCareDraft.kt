package com.thesis.fursight.feature.calendar.domain.model

import java.time.LocalDate
import java.time.LocalTime

data class CalendarCareDraft(
    val petId: String,
    val title: String,
    val dueOn: LocalDate,
    val notes: String,
    val isVetVisit: Boolean,
    val dueTime: LocalTime = LocalTime.of(9, 0)
) {
    init {
        require(petId.isNotBlank())
        require(title.trim().length in 1..200)
        require(notes.length <= 5_000)
        require(!dueOn.isBefore(LocalDate.now()))
    }
}
