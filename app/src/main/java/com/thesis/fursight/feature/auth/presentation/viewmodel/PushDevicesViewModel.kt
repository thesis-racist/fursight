package com.thesis.fursight.feature.auth.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thesis.fursight.core.domain.PushDeviceRepository
import kotlinx.coroutines.launch

class PushDevicesViewModel(
    private val pushDeviceRepository: PushDeviceRepository
) : ViewModel() {
    fun syncOnDashboardEntry() {
        viewModelScope.launch {
            runCatching { pushDeviceRepository.syncCurrentToken() }
        }
    }

    fun unregisterOnSignOut() {
        viewModelScope.launch {
            runCatching { pushDeviceRepository.unregisterCurrentDevice() }
        }
    }
}