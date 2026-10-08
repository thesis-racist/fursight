package com.thesis.fursight.core.domain

interface PushDeviceRepository {
    suspend fun syncCurrentToken(): Result<Unit>
    suspend fun unregisterCurrentDevice(): Result<Unit>
}