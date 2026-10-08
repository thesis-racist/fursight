package com.thesis.fursight.feature.notifications.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thesis.fursight.feature.notifications.domain.model.AppNotification
import com.thesis.fursight.feature.notifications.domain.repository.NotificationRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class NotificationsViewModel(private val repository: NotificationRepository) : ViewModel() {
    private val _items = MutableStateFlow<List<AppNotification>>(emptyList())
    val items = _items.asStateFlow()
    private val _isLoading = MutableStateFlow(false)
    val isLoading = _isLoading.asStateFlow()
    private val _error = MutableStateFlow<String?>(null)
    val error = _error.asStateFlow()

    fun refresh() {
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            repository.load()
                .onSuccess { _items.value = it }
                .onFailure { _error.value = "Could not load notifications. Try again." }
            _isLoading.value = false
        }
    }

    fun markRead(id: String) {
        viewModelScope.launch {
            repository.markRead(id)
                .onSuccess { _items.value = _items.value.map { if (it.id == id) it.copy(isRead = true) else it } }
                .onFailure { _error.value = "Could not mark this notification as read." }
        }
    }

    fun markAllRead() {
        val ids = _items.value.filterNot { it.isRead }.map { it.id }
        if (ids.isEmpty()) return
        viewModelScope.launch {
            repository.markAllRead(ids)
                .onSuccess { _items.value = _items.value.map { it.copy(isRead = true) } }
                .onFailure { _error.value = "Could not mark all notifications as read." }
        }
    }

    fun registerPushIfAllowed() {
        viewModelScope.launch { repository.registerPushIfAllowed() }
    }

    fun updateDeliveryPreferences(notificationsEnabled: Boolean, remindersEnabled: Boolean) {
        viewModelScope.launch {
            repository.updateDeliveryPreferences(notificationsEnabled, remindersEnabled)
                .onFailure { _error.value = "Could not update notification delivery settings." }
        }
    }

    fun unregisterPush(onComplete: () -> Unit) {
        viewModelScope.launch {
            repository.unregisterPush()
            _items.value = emptyList()
            onComplete()
        }
    }
}
