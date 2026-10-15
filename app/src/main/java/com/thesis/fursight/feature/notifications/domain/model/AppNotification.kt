package com.thesis.fursight.feature.notifications.domain.model

data class AppNotification(
    val id: String,
    val title: String,
    val message: String,
    val type: String,
    val createdAt: String,
    val isRead: Boolean
)
