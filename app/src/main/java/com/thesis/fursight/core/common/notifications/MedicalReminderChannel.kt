package com.thesis.fursight.core.common.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build

const val MEDICAL_REMINDERS_CHANNEL_ID = "medical_reminders"

private const val CHANNEL_NAME = "Medical reminders"
private const val CHANNEL_DESCRIPTION = "Due-today and overdue pet-care reminders."

fun createMedicalRemindersChannel(context: Context) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
    val manager = context.getSystemService(NotificationManager::class.java) ?: return
    if (manager.getNotificationChannel(MEDICAL_REMINDERS_CHANNEL_ID) != null) return
    manager.createNotificationChannel(
        NotificationChannel(
            MEDICAL_REMINDERS_CHANNEL_ID,
            CHANNEL_NAME,
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply { description = CHANNEL_DESCRIPTION }
    )
}