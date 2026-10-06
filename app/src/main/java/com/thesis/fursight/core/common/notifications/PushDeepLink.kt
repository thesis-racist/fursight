package com.thesis.fursight.core.common.notifications

const val PUSH_REMINDER_ACTION = "com.thesis.fursight.action.OPEN_MEDICAL_REMINDER"
const val EXTRA_PUSH_NOTIFICATION_ID = "push_notification_id"
const val EXTRA_PUSH_DUE_ON = "push_due_on"

data class PushDeepLink(
    val notificationId: String,
    val dueOn: String?
)

fun parsePushDeepLink(
    action: String?,
    notificationId: String?,
    dueOn: String?
): PushDeepLink? {
    if (action != PUSH_REMINDER_ACTION) return null
    val id = notificationId?.trim().orEmpty()
    if (id.isEmpty()) return null
    return PushDeepLink(notificationId = id, dueOn = dueOn)
}