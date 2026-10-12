package com.thesis.fursight.feature.pets.domain.repository

import com.thesis.fursight.feature.pets.domain.model.BreedCatalog

interface BreedCatalogRepository {
    suspend fun getBreedCatalog(): Result<BreedCatalog>
}
