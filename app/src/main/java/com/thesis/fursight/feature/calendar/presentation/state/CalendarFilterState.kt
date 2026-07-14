package com.thesis.fursight.feature.calendar.presentation.state

import com.thesis.fursight.core.model.Species

internal enum class CalendarPetFilterType {
    ALL,
    DOGS,
    CATS,
    SINGLE
}

internal data class CalendarPetFilterItem(
    val id: String,
    val name: String,
    val species: Species?,
    val imageUri: String?
)