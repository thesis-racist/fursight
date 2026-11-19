package com.thesis.fursight.feature.users.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thesis.fursight.feature.users.domain.repository.AccountAgreement
import com.thesis.fursight.feature.users.domain.repository.AccountAgreementRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

internal data class AccountAgreementState(
    val loaded: Boolean = false,
    val agreement: AccountAgreement? = null,
    val busy: Boolean = false,
    val error: String? = null
)

internal class AccountAgreementViewModel(
    private val repository: AccountAgreementRepository
) : ViewModel() {
    private val _state = MutableStateFlow(AccountAgreementState())
    val state = _state.asStateFlow()
    private var job: Job? = null

    fun load() = run("Couldn’t load your agreements. Check your connection and try again.") {
        repository.load()
    }

    fun acceptTerms() = run("Couldn’t save your agreement. Try again.") {
        repository.acceptTerms()
    }

    fun setAutomaticFuri(enabled: Boolean) = run("Couldn’t save your Furi preference. Try again.") {
        repository.saveFuriChoice(enabled)
    }

    fun clear() {
        job?.cancel()
        job = null
        _state.value = AccountAgreementState()
    }

    private fun run(errorMessage: String, action: suspend () -> AccountAgreement?) {
        if (_state.value.busy) return
        _state.value = _state.value.copy(busy = true, error = null)
        job = viewModelScope.launch {
            try {
                _state.value = AccountAgreementState(loaded = true, agreement = action())
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                _state.value = _state.value.copy(busy = false, error = errorMessage)
            }
        }
    }
}
