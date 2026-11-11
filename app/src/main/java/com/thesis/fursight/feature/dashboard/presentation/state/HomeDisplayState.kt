package com.thesis.fursight.feature.dashboard.presentation.state

internal enum class ProfileQuickLogType {
    /** Appetite, stool and energy in one sheet (only the ones still missing today). */
    DailyCheck,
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