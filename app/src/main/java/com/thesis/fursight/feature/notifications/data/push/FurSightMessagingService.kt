package com.thesis.fursight.feature.notifications.data.push

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.thesis.fursight.MainActivity
import com.thesis.fursight.R
import com.thesis.fursight.core.network.SupabaseClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull

class FurSightMessagingService : FirebaseMessagingService() {
    override fun onNewToken(token: String) {
        val registrar = PushRegistration(this, SupabaseClient.auth, SupabaseClient.postgrest)
        runBlocking(Dispatchers.IO) {
            withTimeoutOrNull(5_000) { runCatching { registrar.registerToken(token) } }
        }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        val title = message.notification?.title ?: return
        val body = message.notification?.body ?: return
        val manager = getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= 26) {
            manager.createNotificationChannel(
                NotificationChannel("medical_reminders", "FurSight alerts", NotificationManager.IMPORTANCE_DEFAULT)
            )
        }
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra("open_notifications", true)
        }
        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = buildReminderNotification(this, title, body, pendingIntent)
        val id = message.data["notificationId"]?.hashCode() ?: message.messageId?.hashCode() ?: 0
        manager.notify(id, notification)
    }
}

/**
 * The phone notification for a FurSight reminder: the one-colour FurSight paw in the status bar,
 * tinted the logo green. Newer Android shows the full-colour app logo beside the text by itself,
 * so no large icon is added (it would show the logo twice).
 */
internal fun buildReminderNotification(
    context: Context,
    title: String,
    body: String,
    contentIntent: PendingIntent?
): Notification =
    NotificationCompat.Builder(context, "medical_reminders")
        .setSmallIcon(R.drawable.ic_notification)
        .setColor(ContextCompat.getColor(context, R.color.fursight_logo_green))
        .setContentTitle(title)
        .setContentText(body)
        // Longer reminders (streak, several missing checks) expand instead of being cut off.
        .setStyle(NotificationCompat.BigTextStyle().bigText(body))
        .setAutoCancel(true)
        .setContentIntent(contentIntent)
        .build()
