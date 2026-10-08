package com.thesis.fursight.core.common.notifications

import java.time.LocalDate

const val PUSH_TYPE_MEDICAL_DUE = "MEDICAL_DUE"
const val PUSH_TYPE_DAILY_LOG = "DAILY_LOG"

fun isActionablePush(
    notificationType: String?,
    dueOn: String?,
    today: LocalDate = LocalDate.now()
): Boolean {
    if (notificationType !in setOf(PUSH_TYPE_MEDICAL_DUE, PUSH_TYPE_DAILY_LOG)) return false
    val due = runCatching { LocalDate.parse(dueOn) }.getOrNull() ?: return false
    return !due.isAfter(today)
}
