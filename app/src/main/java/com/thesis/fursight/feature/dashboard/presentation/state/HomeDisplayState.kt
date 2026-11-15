package com.thesis.fursight.feature.dashboard.presentation.state

/**
 * The Wellness card, the Care Trophy and the profile's Care score chip are hidden (owner
 * decision, 2026-11-13). Both scores still run inside: Reminders rank by Care, the streak feeds
 * the inbox, and the pet state is the one health signal owners see. Flip to show them again.
 */
internal const val SHOW_SCORE_CARDS = false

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