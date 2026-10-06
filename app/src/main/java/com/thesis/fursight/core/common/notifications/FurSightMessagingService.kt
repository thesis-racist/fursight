package com.thesis.fursight.core.common.notifications

import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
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
        val notificationId = message.data["notificationId"].orEmpty()
        val notificationType = message.data["notificationType"]
        val dueOn = message.data["dueOn"]
        if (notificationId.isBlank()) return
        if (!isActionablePush(notificationType, dueOn)) return
        val title = message.notification?.title.orEmpty()
        val body = message.notification?.body.orEmpty()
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