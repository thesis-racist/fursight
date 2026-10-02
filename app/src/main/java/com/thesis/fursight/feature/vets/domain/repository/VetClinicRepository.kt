package com.thesis.fursight.feature.vets.domain.repository

import com.thesis.fursight.feature.vets.domain.model.VetClinic

interface VetClinicRepository {
    suspend fun nearby(latitude: Double, longitude: Double, radiusMeters: Int): Result<List<VetClinic>>
}
