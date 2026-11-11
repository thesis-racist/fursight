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

    /** Removes it from the inbox at once; puts it back if the server refuses. */
    fun dismiss(id: String) = dismiss(listOf(id))

    /** Removes them from the inbox at once in one request; puts them back if the server refuses. */
    fun dismiss(ids: List<String>) {
        val wanted = ids.toSet()
        val removed = _items.value.filter { it.id in wanted }
        if (removed.isEmpty()) return
        _items.value = _items.value.filterNot { it.id in wanted }
        viewModelScope.launch {
            repository.dismiss(removed.map { it.id }).onFailure {
                _items.value = (_items.value + removed).sortedByDescending { it.createdAt }
                _error.value = if (removed.size == 1) "Could not remove this notification."
                else "Could not remove these notifications."
            }
        }
    }

    fun markAllRead() = markRead(_items.value.map { it.id })

    /** Marks several notifications read in one request, e.g. a bundle of daily check-ins. */
    fun markRead(ids: List<String>) {
        val unread = ids.toSet().let { wanted -> _items.value.filter { it.id in wanted && !it.isRead }.map { it.id } }
        if (unread.isEmpty()) return
        viewModelScope.launch {
            repository.markAllRead(unread)
                .onSuccess {
                    _items.value = _items.value.map { if (it.id in unread) it.copy(isRead = true) else it }
                }
                .onFailure { _error.value = "Could not mark notifications as read." }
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
