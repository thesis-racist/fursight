package com.thesis.fursight.core.ui.logging.quicklog

internal enum class QuickLogCategory {
    EMOTION,
    APPETITE,
    STOOL,
    WEIGHT,
    VACCINE
}

// Entry names are the stored health_logs.category_code values; labels may change freely,
// names may not. Declaration order is the picker order: normal first, then each swipe one step
// worse (owner decision, 2026-11-13), so the pickers open on the normal card.
internal enum class StoolLevel(val label: String) {
    NORMAL("Normal"),
    SOFT("Soft"),
    HARD("Hard"),
    LOOSE("Loose"),
    MUCUS_PRESENT("Mucus present"),
    DIARRHEA("Diarrhea"),
    BLOOD_PRESENT("Blood present")
}

// Labels describe the pet ("Anxious", not "Anxiety"). LOVE is no longer offered: old LOVE rows
// show and count as Happy through [petEmotionForCode]; the code stays valid in the database.
internal enum class PetEmotion(
    val label: String,
    val catEmoji: String,
    val dogEmoji: String
) {
    JOY("Happy", "😺", "😄"),
    ENERGETIC("Energetic", "😸", "🤩"),
    ANXIETY("Anxious", "🙀", "😬"),
    FEAR("Sad", "😿", "😢"),
    ANGER("Angry", "😾", "😠"),
    LETHARGIC("Tired", "😴", "😴")
}

/** The mood for a stored code; the retired LOVE code reads as Happy. */
internal fun petEmotionForCode(code: String?): PetEmotion? =
    if (code == "LOVE") PetEmotion.JOY else PetEmotion.entries.firstOrNull { it.name == code }

// Best to worst: Excellent, Very good, Normal, Low, Very poor (owner decision, 2026-11-14).
// Only the labels changed: VERY_GOOD reads "Excellent" and GOOD reads "Very good"; the stored
// codes and scores are the same, so older logs keep their meaning.
internal enum class AppetiteLevel(
    val label: String,
    val score: Int
) {
    VERY_GOOD("Excellent", 5),
    GOOD("Very good", 4),
    NORMAL("Normal", 3),
    LOW("Low", 2),
    VERY_POOR("Very poor", 1)
}

internal enum class VaccineLogAction(val label: String) {
    VACCINATED("Record a vaccine"),
    DEWORMED("Log deworming")
}
