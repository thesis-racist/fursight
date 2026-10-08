package com.thesis.fursight.core.domain

interface NotificationDeliveryPreferenceProvider {
    suspend fun areNotificationsEnabled(): Boolean
}
