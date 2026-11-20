package com.thesis.fursight.feature.pets.domain.repository

import com.thesis.fursight.feature.pets.domain.model.VaccinationRecord
import com.thesis.fursight.core.model.Species
import com.thesis.fursight.feature.pets.domain.model.VaccineOption

interface VaccinationRepository {
    suspend fun getVaccineCatalog(species: Species): Result<List<VaccineOption>>
    suspend fun getRecords(petId: String): Result<List<VaccinationRecord>>
    suspend fun addRecord(record: VaccinationRecord): Result<Unit>
    suspend fun updateRecord(record: VaccinationRecord): Result<Unit>
    suspend fun deleteRecord(recordId: String, petId: String): Result<Unit>
}
