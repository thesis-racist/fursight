package com.thesis.fursight.feature.dashboard.domain.model

import java.time.LocalDate
import java.time.LocalTime

data class UpcomingCare(
    val id: String,
    val petId: String,
    val title: String,
    val recordType: String,
    val dueOn: LocalDate,
    val notes: String = "",
    val dueTime: LocalTime? = null
)
