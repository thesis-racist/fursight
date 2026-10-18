package com.thesis.fursight.core.ui.logging

import com.thesis.fursight.R
import com.thesis.fursight.core.model.LogEntry
import com.thesis.fursight.core.model.Species
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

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

internal fun appetiteIconFromNote(note: String): Int {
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

internal fun stoolIconFromNote(note: String): Int {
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

internal fun energyEmotionIconFromNote(
    note: String,
    species: Species?
): Int {
    val value = note.lowercase()
    return when (species) {
        Species.CAT -> when {
            "joy" in value -> R.drawable.cat_joy
            "fear" in value -> R.drawable.cat_sad
            "anger" in value -> R.drawable.cat_anger
            "anxiety" in value -> R.drawable.cat_anxiety
            "love" in value || "affection" in value -> R.drawable.cat_love
            else -> R.drawable.ic_energy_cat
        }
        Species.DOG -> when {
            "joy" in value -> R.drawable.dog_joy
            "fear" in value -> R.drawable.dog_sad
            "anger" in value -> R.drawable.dog_anger
            "anxiety" in value -> R.drawable.dog_anxiety
            "love" in value || "affection" in value -> R.drawable.dog_love
            else -> R.drawable.ic_energy_dog
        }
        else -> R.drawable.ic_energy_dog
    }
}
