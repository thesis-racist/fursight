package com.thesis.fursight.feature.pets.domain.repository

import com.thesis.fursight.feature.pets.domain.model.VaccinationRecord

interface VaccinationRepository {
    suspend fun getRecords(petId: String): Result<List<VaccinationRecord>>
    suspend fun addRecord(record: VaccinationRecord): Result<Unit>
    suspend fun updateRecord(record: VaccinationRecord): Result<Unit>
    suspend fun deleteRecord(recordId: String, petId: String): Result<Unit>
}
