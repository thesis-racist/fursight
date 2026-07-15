package com.thesis.fursight.feature.pets.presentation.components

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

internal fun formatWeight(value: Double?): String {
    val safeValue: Double = value ?: 0.0
    return if (safeValue.rem(1.0) == 0.0) {
        safeValue.toInt().toString()
    } else {
        String.format(Locale.US, "%.1f", safeValue)
    }
}

internal fun formatFullDate(value: Long): String {
    val formatter = SimpleDateFormat("MMMM dd, yyyy", Locale.getDefault())
    return formatter.format(Date(value))
}

internal fun formatShortDate(value: Long): String {
    val formatter = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
    return formatter.format(Date(value))
}

internal fun defaultBirthDateMillis(): Long {
    val calendar: Calendar = Calendar.getInstance()
    calendar.add(Calendar.YEAR, -1)
    return calendar.timeInMillis
}