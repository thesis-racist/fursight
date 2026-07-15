package com.thesis.fursight.feature.dashboard.presentation.state

internal enum class ProfileQuickLogType {
    Appetite,
    Stool,
    Energy,
    Weight,
    VaccineDeworm
}

internal enum class PetViewMode {
    GRID,
    LIST
}

internal enum class PetFilter {
    ALL,
    DOGS,
    CATS,
    VACCINATED,
    NEEDS_VACCINE
}