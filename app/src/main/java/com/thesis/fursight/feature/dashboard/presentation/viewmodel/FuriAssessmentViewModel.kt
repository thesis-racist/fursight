package com.thesis.fursight.feature.dashboard.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thesis.fursight.feature.dashboard.domain.repository.FuriAssessmentLimitReached
import com.thesis.fursight.feature.dashboard.domain.repository.FuriAssessmentRepository
import com.thesis.fursight.feature.dashboard.presentation.state.FuriAssessmentInput
import com.thesis.fursight.feature.dashboard.presentation.state.FuriAssessmentState
import com.thesis.fursight.feature.dashboard.presentation.state.PetAssessmentState
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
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

    fun assess(input: FuriAssessmentInput) {
        val petId = input.pet.id
        val current = _assessments.value[petId]
        if (current?.input == input && current.state.isLoading) return
        requests.remove(petId)?.cancel()
        val pending = showLoading(input)
        val job = viewModelScope.launch(start = CoroutineStart.LAZY) {
            try {
                val state = request(pending, automatic = false)
                currentCoroutineContext().ensureActive()
                complete(pending, state)
            } finally {
                if (requests[petId] === currentCoroutineContext()[Job]) {
                    requests.remove(petId)
                    if (automaticInputs.any { it.pet.id == petId && it != input }) {
                        updateAutomaticInputs(automaticInputs)
                    }
                }
            }
        }
        requests[petId] = job
        job.start()
    }

    fun updateAutomaticInputs(inputs: List<FuriAssessmentInput>) {
        automaticInputs = inputs
        if (inputs.isEmpty()) {
            stopAutomatic()
            return
        }
        if (automaticJob?.isActive == true || inputs.none(::isDue)) return
        automaticJob = viewModelScope.launch {
            delay(AUTOMATIC_DEBOUNCE_MS)
            val attempts = mutableMapOf<FuriAssessmentInput, Int>()
            var hasWaitedForRateLimit = false
            while (true) {
                val due = automaticInputs.filter(::isDue)
                val input = due.firstOrNull { it !in attempts } ?: run {
                    if (due.none { attempts[it] == 1 }) return@launch
                    delay(TRANSIENT_RETRY_MS)
                    automaticInputs.firstOrNull { isDue(it) && (attempts[it] ?: 0) < 2 }
                } ?: continue
                attempts[input] = (attempts[input] ?: 0) + 1
                val state = assessAutomatically(input)
                if (state is FuriAssessmentState.Failed && state.rateLimited) {
                    if (hasWaitedForRateLimit) return@launch
                    hasWaitedForRateLimit = true
                    delay(RATE_LIMIT_RETRY_MS)
                }
            }
        }
    }

    private fun isDue(input: FuriAssessmentInput): Boolean {
        val current = _assessments.value[input.pet.id]
        return requests[input.pet.id]?.isActive != true &&
            (current?.input != input || current.state is FuriAssessmentState.Failed ||
                (current.state as? FuriAssessmentState.Ready)?.assessment?.isFallback == true)
    }

    private suspend fun assessAutomatically(input: FuriAssessmentInput): FuriAssessmentState {
        val previous = _assessments.value[input.pet.id]
        val pending = showLoading(input)
        try {
            val result = request(pending, automatic = true)
            currentCoroutineContext().ensureActive()
            if (input in automaticInputs) complete(pending, result)
            return result
        } finally {
            replacePending(pending, previous)
        }
    }

    fun clear() {
        updateAutomaticInputs(emptyList())
        val manualRequests = requests.values.toList()
        requests.clear()
        manualRequests.forEach(Job::cancel)
        _assessments.value = emptyMap()
    }

    private fun stopAutomatic() {
        automaticJob?.cancel()
        automaticJob = null
    }

    private fun replacePending(pending: PetAssessmentState, replacement: PetAssessmentState?) {
        val petId = pending.input.pet.id
        _assessments.update { states ->
            if (states[petId] !== pending) states
            else if (replacement == null) states - petId
            else states + (petId to replacement)
        }
    }

    private suspend fun request(pending: PetAssessmentState, automatic: Boolean): FuriAssessmentState =
        repository.assess(pending.input.pet.id, pending.input.today, automatic).fold(
            onSuccess = { FuriAssessmentState.Ready(it) },
            onFailure = { error ->
                FuriAssessmentState.Failed(
                    if (error is FuriAssessmentLimitReached) {
                        "You’ve reached the Furi request limit. Try again later."
                    } else {
                        "Furi couldn’t complete the review. Try again in a moment."
                    },
                    rateLimited = error is FuriAssessmentLimitReached,
                    previous = pending.lastReady
                )
            }
        )

    private fun showLoading(input: FuriAssessmentInput): PetAssessmentState {
        val previous = _assessments.value[input.pet.id]?.lastReady
        val state = if (previous == null) FuriAssessmentState.Loading else FuriAssessmentState.Refreshing(previous)
        return PetAssessmentState(input, state, previous).also { pending ->
            _assessments.update { it + (input.pet.id to pending) }
        }
    }

    private fun complete(pending: PetAssessmentState, state: FuriAssessmentState) {
        val lastReady = (state as? FuriAssessmentState.Ready)?.assessment ?: pending.lastReady
        replacePending(pending, PetAssessmentState(pending.input, state, lastReady))
    }

    private companion object {
        const val AUTOMATIC_DEBOUNCE_MS = 750L
        const val TRANSIENT_RETRY_MS = 10_000L
        const val RATE_LIMIT_RETRY_MS = 60_000L
    }
}
