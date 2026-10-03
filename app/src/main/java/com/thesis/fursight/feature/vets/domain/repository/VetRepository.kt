package com.thesis.fursight.feature.vets.domain.repository

import com.thesis.fursight.feature.vets.domain.model.VetClinic

interface VetRepository {
    suspend fun fetchNearbyClinics(
        latitude: Double,
        longitude: Double,
        radiusMeters: Int
    ): Result<List<VetClinic>>
}