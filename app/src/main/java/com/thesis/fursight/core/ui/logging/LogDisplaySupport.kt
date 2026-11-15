package com.thesis.fursight.core.ui.logging

import com.thesis.fursight.R
import com.thesis.fursight.core.model.LogEntry
import com.thesis.fursight.core.model.LogType
import com.thesis.fursight.core.ui.logging.quicklog.AppetiteLevel
import com.thesis.fursight.core.ui.logging.quicklog.StoolLevel
import com.thesis.fursight.core.model.Species
import com.thesis.fursight.core.ui.logging.quicklog.PetEmotion
import com.thesis.fursight.core.ui.logging.quicklog.emotionImageRes
import com.thesis.fursight.core.ui.logging.quicklog.energyIconResForSpecies
import com.thesis.fursight.core.ui.logging.quicklog.petEmotionForCode
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * The owner's word for a stored daily-check code ("Anxious", "Very poor", "Blood present"), so
 * log history reads the same as the pickers. Null for other log types or unknown codes.
 */
internal fun dailyCheckLabel(type: LogType, code: String?): String? = when (type) {
    LogType.APPETITE -> AppetiteLevel.entries.firstOrNull { it.name == code }?.label
    LogType.STOOL -> StoolLevel.entries.firstOrNull { it.name == code }?.label
    LogType.ENERGY -> petEmotionForCode(code)?.label
    else -> null
}

// Labels the appetite picker saved into notes before 2026-11-14, when GOOD read "Good" and
// VERY_GOOD read "Very good". They now read "Very good" and "Excellent".
private val OLDER_APPETITE_LABELS = mapOf("GOOD" to "Good", "VERY_GOOD" to "Very good")

/**
 * True when [text] is only the picker word saved with a daily check (today's or an older one), so
 * screens can hide it instead of showing "Good" under a "Very good" headline.
 */
internal fun isSavedCheckLabel(type: LogType, code: String?, text: String): Boolean {
    val value = text.trim()
    if (value.isEmpty()) return false
    val current = dailyCheckLabel(type, code)
    return value.equals(current, ignoreCase = true) ||
        (type == LogType.APPETITE && value.equals(OLDER_APPETITE_LABELS[code], ignoreCase = true))
}

internal fun formatLogType(raw: String): String {
    return raw
        .replace("_", " ")
        .lowercase()
        .replaceFirstChar { it.uppercase() }
}

internal fun formatLogDate(createdAtMillis: Long): String {
    val dateTime = Instant.ofEpochMilli(createdAtMillis)
        .atZone(ZoneId.systemDefault())
        .toLocalDateTime()
    return dateTime.format(DateTimeFormatter.ofPattern("MMM d, yyyy"))
}

internal fun formatLogTime(createdAtMillis: Long): String {
    val dateTime = Instant.ofEpochMilli(createdAtMillis)
        .atZone(ZoneId.systemDefault())
        .toLocalDateTime()
    return dateTime.format(DateTimeFormatter.ofPattern("h:mm a"))
}

internal fun formatLogTime(log: LogEntry): String =
    log.loggedAtTime?.format(DateTimeFormatter.ofPattern("h:mm a"))
        ?: formatLogTime(log.createdAtMillis)

internal fun formatLogDate(log: LogEntry): String =
    if (log.loggedAtTime == null) {
        formatLogDate(log.createdAtMillis)
    } else {
        log.date.format(DateTimeFormatter.ofPattern("MMM d, yyyy"))
    }

/**
 * Appetite icon from the stored [categoryCode]. Note text is only a fallback for old rows
 * without one, so a free-text note such as "good walk" can never change the icon.
 */
internal fun appetiteIcon(categoryCode: String?, note: String): Int = when (categoryCode) {
    "VERY_POOR" -> R.drawable.ic_appetite_very_poor
    "LOW" -> R.drawable.ic_appetite_low
    "NORMAL" -> R.drawable.ic_appetite_normal
    "GOOD" -> R.drawable.ic_appetite_good
    "VERY_GOOD" -> R.drawable.ic_appetite_very_good
    else -> appetiteIconFromNote(note)
}

/** Stool icon from the stored [categoryCode]; note text is only a fallback for old rows. */
internal fun stoolIcon(categoryCode: String?, note: String): Int = when (categoryCode) {
    "BLOOD_PRESENT" -> R.drawable.ic_stool_blood
    "MUCUS_PRESENT" -> R.drawable.ic_stool_mucus
    "DIARRHEA" -> R.drawable.ic_stool_diarrhea
    "LOOSE" -> R.drawable.ic_stool_loose
    "SOFT" -> R.drawable.ic_stool_soft
    "HARD" -> R.drawable.ic_stool_hard
    "NORMAL" -> R.drawable.ic_stool_normal
    else -> stoolIconFromNote(note)
}

private fun appetiteIconFromNote(note: String): Int {
    val value = note.lowercase()
    return when {
        "very poor" in value -> R.drawable.ic_appetite_very_poor
        "very good" in value -> R.drawable.ic_appetite_very_good
        "low" in value -> R.drawable.ic_appetite_low
        "good" in value -> R.drawable.ic_appetite_good
        "normal" in value -> R.drawable.ic_appetite_normal
        else -> R.drawable.ic_appetite_normal
    }
}

private fun stoolIconFromNote(note: String): Int {
    val value = note.lowercase()
    return when {
        "blood" in value -> R.drawable.ic_stool_blood
        "mucus" in value -> R.drawable.ic_stool_mucus
        "diarrhea" in value -> R.drawable.ic_stool_diarrhea
        "loose" in value -> R.drawable.ic_stool_loose
        "soft" in value -> R.drawable.ic_stool_soft
        "hard" in value -> R.drawable.ic_stool_hard
        "normal" in value -> R.drawable.ic_stool_normal
        else -> R.drawable.ic_stool_normal
    }
}

/**
 * Mood icon for an ENERGY log. The stored [categoryCode] decides the mood, so label
 * changes never break old rows; the note text is only a fallback for rows without one.
 */
internal fun energyEmotionIcon(
    categoryCode: String?,
    note: String,
    species: Species?
): Int {
    val resolvedSpecies = species ?: Species.DOG
    val emotion = petEmotionForCode(categoryCode) ?: emotionFromNote(note)
    return emotion?.let { emotionImageRes(resolvedSpecies, it) }
        ?: energyIconResForSpecies(resolvedSpecies)
}

private fun emotionFromNote(note: String): PetEmotion? {
    val value = note.lowercase()
    return when {
        "joy" in value || "happy" in value -> PetEmotion.JOY
        "fear" in value || "sad" in value -> PetEmotion.FEAR
        "anger" in value || "angry" in value -> PetEmotion.ANGER
        "anxiety" in value || "anxious" in value -> PetEmotion.ANXIETY
        "energetic" in value -> PetEmotion.ENERGETIC
        "tired" in value || "lethargic" in value -> PetEmotion.LETHARGIC
        // Love is retired and reads as Happy.
        "love" in value || "affection" in value -> PetEmotion.JOY
        else -> null
    }
}
