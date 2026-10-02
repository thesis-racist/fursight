package com.thesis.fursight.feature.vets.data.repository

import com.thesis.fursight.feature.vets.data.remote.SupabaseVetDataSource
import com.thesis.fursight.feature.vets.domain.model.VetClinic
import com.thesis.fursight.feature.vets.domain.repository.VetRepository

class DefaultVetRepository(
    private val remoteDataSource: SupabaseVetDataSource
) : VetRepository {

    override suspend fun fetchNearbyClinics(
        latitude: Double,
        longitude: Double,
        radiusMeters: Int
    ): Result<List<VetClinic>> {
        return remoteDataSource.fetchNearbyClinics(latitude, longitude, radiusMeters)
    }
}