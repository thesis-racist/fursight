package com.thesis.fursight.feature.notifications.domain.repository

import com.thesis.fursight.feature.notifications.domain.model.AppNotification

interface NotificationRepository {
    suspend fun load(): Result<List<AppNotification>>
    suspend fun markRead(id: String): Result<Unit>
    suspend fun dismiss(ids: List<String>): Result<Unit>
    suspend fun markAllRead(ids: List<String>): Result<Unit>
    suspend fun registerPushIfAllowed(): Result<Unit>
    suspend fun updateDeliveryPreferences(notificationsEnabled: Boolean, remindersEnabled: Boolean): Result<Unit>
    suspend fun unregisterPush(): Result<Unit>
}
