package com.thesis.fursight.core.common.notifications

import java.time.LocalDate

const val PUSH_TYPE_MEDICAL_DUE = "MEDICAL_DUE"

fun isActionablePush(
    notificationType: String?,
    dueOn: String?,
    today: LocalDate = LocalDate.now()
): Boolean {
    if (notificationType != PUSH_TYPE_MEDICAL_DUE) return false
    val due = runCatching { LocalDate.parse(dueOn) }.getOrNull() ?: return false
    return !due.isAfter(today)
}