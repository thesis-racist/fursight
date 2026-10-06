package com.thesis.fursight.core.common.notifications

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.thesis.fursight.R

private const val MAX_TITLE_LENGTH = 120
private const val MAX_MESSAGE_LENGTH = 500

fun showMedicalReminder(
    context: Context,
    title: String,
    message: String,
    notificationId: String,
    dueOn: String?
) {
    if (notificationId.isBlank()) return
    // POST_NOTIFICATIONS is only a runtime permission on API 33+; below that it
    // is install-time, so checkSelfPermission would wrongly report denial.
    val canPost = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    if (!canPost) return
    createMedicalRemindersChannel(context)
    val safeTitle = title.trim().take(MAX_TITLE_LENGTH)
    val safeMessage = message.trim().take(MAX_MESSAGE_LENGTH)
    if (safeTitle.isEmpty() || safeMessage.isEmpty()) return
    val notification = NotificationCompat.Builder(context, MEDICAL_REMINDERS_CHANNEL_ID)
        .setSmallIcon(R.mipmap.ic_launcher)
        .setContentTitle(safeTitle)
        .setContentText(safeMessage)
        .setStyle(NotificationCompat.BigTextStyle().bigText(safeMessage))
        .setPriority(NotificationCompat.PRIORITY_DEFAULT)
        .setDefaults(NotificationCompat.DEFAULT_ALL)
        .setAutoCancel(true)
        .setContentIntent(pushTapIntent(context, notificationId, dueOn))
        .build()
    runCatching {
        NotificationManagerCompat.from(context).notify(
            pushNotificationTag(notificationId),
            notificationId.hashCode(),
            notification
        )
    }
}