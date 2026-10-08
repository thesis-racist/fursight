package com.thesis.fursight.core.common.notifications

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.thesis.fursight.MainActivity

fun pushNotificationTag(notificationId: String): String = "medical_due_$notificationId"

fun pushTapIntent(
    context: Context,
    notificationId: String,
    dueOn: String?
): PendingIntent {
    val intent = Intent(context, MainActivity::class.java).apply {
        action = PUSH_REMINDER_ACTION
        putExtra(EXTRA_PUSH_NOTIFICATION_ID, notificationId)
        dueOn?.let { putExtra(EXTRA_PUSH_DUE_ON, it) }
    }
    return PendingIntent.getActivity(
        context,
        notificationId.hashCode(),
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
}