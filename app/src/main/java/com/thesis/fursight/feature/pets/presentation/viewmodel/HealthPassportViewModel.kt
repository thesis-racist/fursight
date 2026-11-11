package com.thesis.fursight.feature.pets.presentation.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thesis.fursight.feature.pets.domain.model.HealthAttachment
import com.thesis.fursight.feature.pets.domain.model.HealthRecord
import com.thesis.fursight.feature.pets.domain.model.HealthStatus
import com.thesis.fursight.feature.pets.domain.model.MAX_CONDITION_AVOID_LENGTH
import com.thesis.fursight.feature.pets.domain.model.MAX_CONDITION_NAME_LENGTH
import com.thesis.fursight.feature.pets.domain.model.MAX_CONDITION_NOTES_LENGTH
import com.thesis.fursight.feature.pets.domain.model.MAX_HEALTH_TITLE_LENGTH
import com.thesis.fursight.feature.pets.domain.model.PetCondition
import com.thesis.fursight.feature.pets.domain.repository.HealthPassportRepository
import java.time.LocalDate
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Health history and special conditions for one pet's Care Passport. */
class HealthPassportViewModel(
    private val repository: HealthPassportRepository,
    private val today: () -> LocalDate = { LocalDate.now() }
) : ViewModel() {
    private val _records = MutableStateFlow<List<HealthRecord>>(emptyList())
    val records = _records.asStateFlow()
    private val _conditions = MutableStateFlow<List<PetCondition>>(emptyList())
    val conditions = _conditions.asStateFlow()
    private val _isLoading = MutableStateFlow(false)
    val isLoading = _isLoading.asStateFlow()
    private val _isSaving = MutableStateFlow(false)
    val isSaving = _isSaving.asStateFlow()
    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage = _errorMessage.asStateFlow()
    private var loadJob: Job? = null
    private var petId: String? = null

    fun load(petId: String) {
        this.petId = petId
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            val records = repository.getHealthRecords(petId)
            val conditions = repository.getConditions(petId)
            records.onSuccess { _records.value = it }
            conditions.onSuccess { _conditions.value = it }
            if (records.isFailure || conditions.isFailure) {
                _errorMessage.value = "Could not load the health history. Try again."
            }
            _isLoading.value = false
        }
    }

    /** Validates, saves, then refreshes so the list shows exactly what is stored. */
    fun saveRecord(record: HealthRecord, isNew: Boolean, onSaved: (HealthRecord) -> Unit = {}) {
        validationError(record)?.let { _errorMessage.value = it; return }
        runSave("Could not save this record. Try again.") {
            repository.saveHealthRecord(record, isNew).onSuccess {
                reload()
                onSaved(record)
            }
        }
    }

    fun deleteRecord(record: HealthRecord, onDeleted: () -> Unit = {}) =
        runSave("Could not delete this record. Try again.") {
            repository.deleteHealthRecord(record).onSuccess {
                _records.value = _records.value.filterNot { it.id == record.id }
                onDeleted()
            }
        }

    fun addPhoto(record: HealthRecord, photo: Uri) =
        runSave("Could not add the photo. Use a JPG or PNG image and try again.") {
            repository.addPhoto(record, photo).onSuccess { attachment ->
                _records.value = _records.value.map {
                    if (it.id == record.id) it.copy(attachments = it.attachments + attachment) else it
                }
            }
        }

    fun deleteAttachment(record: HealthRecord, attachment: HealthAttachment) =
        runSave("Could not remove the photo. Try again.") {
            repository.deleteAttachment(attachment, record.petId).onSuccess {
                _records.value = _records.value.map {
                    if (it.id == record.id) it.copy(attachments = it.attachments.filterNot { a -> a.id == attachment.id })
                    else it
                }
            }
        }

    suspend fun attachmentUrl(attachment: HealthAttachment): String? =
        repository.attachmentUrl(attachment).getOrNull()

    fun saveCondition(condition: PetCondition, isNew: Boolean, onSaved: () -> Unit = {}) {
        conditionError(condition)?.let { _errorMessage.value = it; return }
        runSave("Could not save this condition. Try again.") {
            repository.saveCondition(condition, isNew).onSuccess {
                reload()
                onSaved()
            }
        }
    }

    fun deleteCondition(condition: PetCondition, onDeleted: () -> Unit = {}) =
        runSave("Could not delete this condition. Try again.") {
            repository.deleteCondition(condition).onSuccess {
                _conditions.value = _conditions.value.filterNot { it.id == condition.id }
                onDeleted()
            }
        }

    fun clearError() {
        _errorMessage.value = null
    }

    fun clear() {
        loadJob?.cancel()
        petId = null
        _records.value = emptyList()
        _conditions.value = emptyList()
        _errorMessage.value = null
        _isLoading.value = false
    }

    private fun reload() {
        val id = petId ?: return
        viewModelScope.launch {
            repository.getHealthRecords(id).onSuccess { _records.value = it }
            repository.getConditions(id).onSuccess { _conditions.value = it }
        }
    }

    private fun runSave(failure: String, block: suspend () -> Result<*>) {
        if (_isSaving.value) return
        viewModelScope.launch {
            _isSaving.value = true
            _errorMessage.value = null
            block().onFailure { _errorMessage.value = failure }
            _isSaving.value = false
        }
    }

    internal fun validationError(record: HealthRecord): String? {
        val now = today()
        return when {
            record.title.isBlank() -> "Add what it was, for example the illness or medicine name."
            record.title.trim().length > MAX_HEALTH_TITLE_LENGTH -> "Keep the name under $MAX_HEALTH_TITLE_LENGTH characters."
            record.date.isAfter(now) -> "The date can't be in the future."
            record.status == HealthStatus.RESOLVED && record.resolvedOn?.isBefore(record.date) == true ->
                "The recovery date can't be before it started."
            record.resolvedOn?.isAfter(now) == true -> "The recovery date can't be in the future."
            record.nextDueOn?.isBefore(record.date) == true -> "The next checkup must be after this one."
            record.endsOn?.isBefore(record.date) == true -> "The end date can't be before the start."
            record.notes.length > 5000 -> "Notes are too long."
            else -> null
        }
    }

    internal fun conditionError(condition: PetCondition): String? = when {
        condition.name.isBlank() -> "Add the condition's name, for example \"Chicken allergy\"."
        condition.name.trim().length > MAX_CONDITION_NAME_LENGTH -> "Keep the name under $MAX_CONDITION_NAME_LENGTH characters."
        condition.avoid.length > MAX_CONDITION_AVOID_LENGTH -> "The avoid list is too long."
        condition.notes.length > MAX_CONDITION_NOTES_LENGTH -> "Notes are too long."
        condition.sinceOn?.isAfter(today()) == true -> "The start date can't be in the future."
        else -> null
    }
}
