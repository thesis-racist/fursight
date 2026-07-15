package com.thesis.fursight.core.util

import java.util.Calendar

internal fun formatPetAge(birthDateMillis: Long): String {
    val birthCalendar = Calendar.getInstance().apply {
        timeInMillis = birthDateMillis
    }
    val todayCalendar = Calendar.getInstance()

    var years = todayCalendar.get(Calendar.YEAR) - birthCalendar.get(Calendar.YEAR)
    var months = todayCalendar.get(Calendar.MONTH) - birthCalendar.get(Calendar.MONTH)
    val days = todayCalendar.get(Calendar.DAY_OF_MONTH) - birthCalendar.get(Calendar.DAY_OF_MONTH)

    if (days < 0) {
        months -= 1
    }

    if (months < 0) {
        years -= 1
        months += 12
    }

    if (years < 0) years = 0

    if (years == 0) {
        return when {
            months <= 0 -> "0 mo"
            months == 1 -> "1 mo"
            else -> "$months mos"
        }
    }

    return if (months <= 0) {
        if (years == 1) "1 yr" else "$years yrs"
    } else {
        val yearsText = if (years == 1) "1 yr" else "$years yrs"
        val monthsText = if (months == 1) "1 mo" else "$months mos"
        "$yearsText $monthsText"
    }
}