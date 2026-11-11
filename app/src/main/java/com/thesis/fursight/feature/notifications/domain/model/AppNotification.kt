package com.thesis.fursight.feature.notifications.domain.model

import java.time.LocalDate

data class AppNotification(
    val id: String,
    val title: String,
    val message: String,
    val type: String,
    val createdAt: String,
    val isRead: Boolean,
    val petId: String? = null,
    /** The care date a MEDICAL_DUE reminder is about, or the day of a DAILY_LOG reminder. */
    val dueOn: LocalDate? = null
) {
    val kind: NotificationKind get() = NotificationKind.of(this)
}

/** How the inbox shows and routes a notification. */
enum class NotificationKind(val label: String) {
    STREAK("Care streak"),
    DAILY_CHECK("Daily check-in"),
    CARE_DATE("Care date"),
    ACCOUNT("Account"),
    OTHER("Update");

    companion object {
        fun of(notification: AppNotification): NotificationKind = when (notification.type) {
            // Streak reminders are daily check-ins whose copy mentions the streak (server-side copy).
            "DAILY_LOG" -> if (notification.title.contains("streak", ignoreCase = true)) STREAK else DAILY_CHECK
            "MEDICAL_DUE" -> CARE_DATE
            "PASSWORD_CHANGED" -> ACCOUNT
            else -> OTHER
        }
    }
}
