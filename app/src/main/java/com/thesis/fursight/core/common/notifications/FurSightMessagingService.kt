package com.thesis.fursight.core.common.notifications

import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.thesis.fursight.core.domain.NotificationDeliveryPreferenceProvider
import com.thesis.fursight.core.domain.PushDeviceRepository
import com.thesis.fursight.core.network.SupabaseClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import org.koin.core.component.KoinComponent
import org.koin.core.component.get

class FurSightMessagingService :
    FirebaseMessagingService(),
    KoinComponent {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onMessageReceived(message: RemoteMessage) {
        serviceScope.launch {
            val notificationsEnabled = runCatching {
                get<NotificationDeliveryPreferenceProvider>().areNotificationsEnabled()
            }.getOrDefault(false)
            if (!notificationsEnabled) return@launch
            showNotification(message)
        }
    }

    private fun showNotification(message: RemoteMessage) {
        // A foreground arrival is redundant: the user is already in the app,
        // so skip the tray post. The server has already recorded the send and
        // the unread notification row still surfaces in-app.
        if (AppForegroundState.isInForeground) return
        val notificationId = message.data["notificationId"].orEmpty()
        val notificationType = message.data["notificationType"]
        val dueOn = message.data["dueOn"]
        if (notificationId.isBlank()) return
        if (!isActionablePush(notificationType, dueOn)) return
        // Data-only payload carries copy in `data`; the notification-block
        // fallback covers messages sent before the data-only switch.
        val title = message.data["title"]
            ?.takeIf { it.isNotBlank() }
            ?: message.notification?.title.orEmpty()
        val body = message.data["message"]
            ?.takeIf { it.isNotBlank() }
            ?: message.notification?.body.orEmpty()
        if (title.isBlank() || body.isBlank()) return
        showMedicalReminder(this, title, body, notificationId, dueOn)
    }

    override fun onNewToken(token: String) {
        if (runCatching { SupabaseClient.auth.currentUserOrNull() }.getOrNull() == null) return
        serviceScope.launch {
            runCatching { get<PushDeviceRepository>().syncCurrentToken() }
        }
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }
}
