package com.thesis.fursight.core.ui.logging.quicklog

internal enum class QuickLogCategory {
    EMOTION,
    APPETITE,
    STOOL,
    WEIGHT,
    VACCINE
}

internal enum class StoolLevel(val label: String) {
    NORMAL("Normal"),
    SOFT("Soft"),
    LOOSE("Loose"),
    DIARRHEA("Diarrhea"),
    HARD("Hard"),
    BLOOD_PRESENT("Blood present"),
    MUCUS_PRESENT("Mucus present")
}

// Entry names are the stored health_logs.category_code values; labels may change freely,
// names may not. Declaration order is the order shown in the mood picker.
internal enum class PetEmotion(
    val label: String,
    val catEmoji: String,
    val dogEmoji: String
) {
    JOY("Joy", "😺", "😄"),
    LOVE("Love", "😻", "🥰"),
    FEAR("Sad", "😿", "😢"),
    ANXIETY("Anxiety", "🙀", "😬"),
    ENERGETIC("Energetic", "😸", "🤩"),
    ANGER("Anger", "😾", "😠"),
    LETHARGIC("Tired", "😴", "😴")
}

internal enum class AppetiteLevel(
    val label: String,
    val score: Int
) {
    VERY_POOR("Very poor", 1),
    LOW("Low", 2),
    NORMAL("Normal", 3),
    GOOD("Good", 4),
    VERY_GOOD("Very good", 5)
}

internal enum class VaccineLogAction(val label: String) {
    VACCINATED("Record a vaccine"),
    DEWORMED("Log deworming")
}
