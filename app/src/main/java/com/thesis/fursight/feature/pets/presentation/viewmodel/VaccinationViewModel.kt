package com.thesis.fursight.feature.pets.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thesis.fursight.feature.pets.domain.model.MAX_PRC_NUMBER_LENGTH
import com.thesis.fursight.feature.pets.domain.model.PassportRecordType
import com.thesis.fursight.feature.pets.domain.model.VaccinationRecord
import com.thesis.fursight.feature.pets.domain.repository.VaccinationRepository
import java.time.LocalDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.ensureActive
import com.thesis.fursight.core.model.Species
import com.thesis.fursight.feature.pets.domain.model.VaccineCatalog
import com.thesis.fursight.feature.pets.presentation.state.VaccineCatalogUiState

class VaccinationViewModel(private val repository: VaccinationRepository) : ViewModel() {
    private val _records = MutableStateFlow<List<VaccinationRecord>>(emptyList())
    val records = _records.asStateFlow()
    private val _isLoading = MutableStateFlow(false)
    val isLoading = _isLoading.asStateFlow()
    private val _isSaving = MutableStateFlow(false)
    val isSaving = _isSaving.asStateFlow()
    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage = _errorMessage.asStateFlow()
    private var loadJob: Job? = null
    private var catalogJob: Job? = null
    private val _vaccineCatalog = MutableStateFlow(VaccineCatalogUiState())
    val vaccineCatalog = _vaccineCatalog.asStateFlow()

    fun loadVaccineCatalog(species: Species) {
        catalogJob?.cancel()
        _vaccineCatalog.value = VaccineCatalogUiState(species, VaccineCatalog.forSpecies(species), isLoading = true)
        catalogJob = viewModelScope.launch {
            val result = repository.getVaccineCatalog(species)
            ensureActive()
            _vaccineCatalog.value = VaccineCatalogUiState(
                species = species,
                options = VaccineCatalog.withReferences(species, result.getOrDefault(emptyList())),
                isUnavailable = result.isFailure || result.getOrNull().isNullOrEmpty(),
            )
        }
    }

    fun load(petId: String) {
        loadJob?.cancel()
        _records.value = emptyList()
        loadJob = viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            repository.getRecords(petId)
                .onSuccess { _records.value = it }
                .onFailure { _errorMessage.value = "Could not load care records. Try again." }
            _isLoading.value = false
        }
    }

    fun add(record: VaccinationRecord, onSuccess: (VaccinationRecord) -> Unit) {
        if (_isSaving.value) return
        if (!isValid(record)) return
        viewModelScope.launch {
            _isSaving.value = true
            _errorMessage.value = null
            repository.addRecord(record)
                .onSuccess {
                    _records.value = (listOf(record) + _records.value)
                        .sortedByDescending { it.dateGiven }
                    onSuccess(record)
                }
                .onFailure { _errorMessage.value = "Could not save the record. Try again." }
            _isSaving.value = false
        }
    }

    fun update(record: VaccinationRecord, onSuccess: (VaccinationRecord) -> Unit) {
        if (_isSaving.value) return
        if (!isValid(record)) return
        viewModelScope.launch {
            _isSaving.value = true
            _errorMessage.value = null
            repository.updateRecord(record)
                .onSuccess {
                    _records.value = _records.value
                        .map { existing -> if (existing.id == record.id) record else existing }
                        .sortedByDescending { it.dateGiven }
                    onSuccess(record)
                }
                .onFailure { _errorMessage.value = "Could not update the record. Try again." }
            _isSaving.value = false
        }
    }

    fun delete(record: VaccinationRecord, onSuccess: (VaccinationRecord) -> Unit) {
        if (_isSaving.value) return
        viewModelScope.launch {
            _isSaving.value = true
            _errorMessage.value = null
            repository.deleteRecord(record.id, record.petId)
                .onSuccess {
                    _records.value = _records.value.filterNot { it.id == record.id }
                    onSuccess(record)
                }
                .onFailure { _errorMessage.value = "Could not delete the record. Try again." }
            _isSaving.value = false
        }
    }

    private fun isValid(record: VaccinationRecord): Boolean {
        val isValid = !record.dateGiven.isAfter(LocalDate.now()) &&
            record.nextDueOn?.isBefore(record.dateGiven) != true &&
            record.vaccineName.isNotBlank() && record.vaccineName.length <= 200 &&
            record.expiresOn != null && record.productName.orEmpty().length <= 200 &&
            (record.recordType != PassportRecordType.DEWORMING || !record.productName.isNullOrBlank()) &&
            record.expiresOn?.isBefore(record.dateGiven) != true &&
            record.providerName.orEmpty().length <= 200 &&
            record.administeringVeterinarian.orEmpty().length <= 200 &&
            record.prcNumber.orEmpty().length <= MAX_PRC_NUMBER_LENGTH && record.notes.length <= 5000
        if (!isValid) _errorMessage.value = "Check the record dates and details."
        return isValid
    }

    fun clearError() {
        _errorMessage.value = null
    }

    fun clear() {
        loadJob?.cancel()
        catalogJob?.cancel()
        _vaccineCatalog.value = VaccineCatalogUiState()
        _records.value = emptyList()
        _errorMessage.value = null
        _isLoading.value = false
    }
}
