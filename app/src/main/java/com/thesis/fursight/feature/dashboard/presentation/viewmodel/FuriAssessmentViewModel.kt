package com.thesis.fursight.feature.dashboard.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thesis.fursight.feature.dashboard.domain.repository.FuriAssessmentLimitReached
import com.thesis.fursight.feature.dashboard.domain.repository.FuriAssessmentRepository
import com.thesis.fursight.feature.dashboard.presentation.state.FuriAssessmentInput
import com.thesis.fursight.feature.dashboard.presentation.state.FuriAssessmentState
import com.thesis.fursight.feature.dashboard.presentation.state.PetAssessmentState
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal class FuriAssessmentViewModel(
    private val repository: FuriAssessmentRepository
) : ViewModel() {
    private val _assessments = MutableStateFlow<Map<String, PetAssessmentState>>(emptyMap())
    val assessments = _assessments.asStateFlow()
    private val requests = mutableMapOf<String, Job>()
    private var automaticInputs = emptyList<FuriAssessmentInput>()
    private var automaticJob: Job? = null
    private var automaticInputInFlight: FuriAssessmentInput? = null

    fun assess(input: FuriAssessmentInput) {
        val petId = input.pet.id
        val current = _assessments.value[petId]
        if (current?.input == input && current.state == FuriAssessmentState.Loading) return
        requests.remove(petId)?.cancel()
        setState(input, FuriAssessmentState.Loading)
        requests[petId] = viewModelScope.launch {
            setState(input, request(input, automatic = false))
        }
    }

    fun updateAutomaticInputs(inputs: List<FuriAssessmentInput>) {
        automaticInputs = inputs
        if (inputs.isEmpty()) {
            stopAutomatic()
            return
        }
        if (automaticJob?.isActive == true) return
        automaticJob = viewModelScope.launch {
            delay(750)
            while (true) {
                val input = automaticInputs.firstOrNull {
                    _assessments.value[it.pet.id]?.input != it && requests[it.pet.id]?.isActive != true
                } ?: break
                automaticInputInFlight = input
                setState(input, FuriAssessmentState.Loading)
                val state = request(input, automatic = true)
                if (_assessments.value[input.pet.id] == PetAssessmentState(input, FuriAssessmentState.Loading)) {
                    if (input in automaticInputs) setState(input, state) else clearPending(input)
                }
                automaticInputInFlight = null
                if (state is FuriAssessmentState.Failed && state.rateLimited) break
            }
        }
    }

    fun clear() {
        stopAutomatic()
        requests.values.forEach(Job::cancel)
        requests.clear()
        _assessments.value = emptyMap()
    }

    private fun stopAutomatic() {
        automaticJob?.cancel()
        automaticJob = null
        automaticInputInFlight?.let(::clearPending)
        automaticInputInFlight = null
    }

    private fun clearPending(input: FuriAssessmentInput) {
        _assessments.update { states ->
            if (states[input.pet.id] == PetAssessmentState(input, FuriAssessmentState.Loading)) {
                states - input.pet.id
            } else states
        }
    }

    private suspend fun request(input: FuriAssessmentInput, automatic: Boolean): FuriAssessmentState =
        repository.assess(input.pet.id, input.today, automatic).fold(
            onSuccess = { FuriAssessmentState.Ready(it) },
            onFailure = { error ->
                FuriAssessmentState.Failed(
                    if (error is FuriAssessmentLimitReached) {
                        "You’ve reached the Furi request limit. Try again later."
                    } else {
                        "Furi couldn’t assess this pet. Try again in a moment."
                    },
                    rateLimited = error is FuriAssessmentLimitReached
                )
            }
        )

    private fun setState(input: FuriAssessmentInput, state: FuriAssessmentState) {
        _assessments.update { it + (input.pet.id to PetAssessmentState(input, state)) }
    }
}
