package com.thesis.fursight.feature.calendar.domain.model

import java.time.LocalDate

data class CalendarCareDraft(
    val petId: String,
    val title: String,
    val dueOn: LocalDate,
    val notes: String,
    val isVetVisit: Boolean
) {
    init {
        require(petId.isNotBlank())
        require(title.trim().length in 1..200)
        require(notes.length <= 5_000)
        require(!dueOn.isBefore(LocalDate.now()))
    }
}
