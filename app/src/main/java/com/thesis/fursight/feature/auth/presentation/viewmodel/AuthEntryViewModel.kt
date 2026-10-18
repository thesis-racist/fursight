package com.thesis.fursight.feature.auth.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thesis.fursight.feature.auth.data.local.AuthEntryStore
import com.thesis.fursight.feature.auth.domain.model.RememberedAccount
import com.thesis.fursight.feature.auth.presentation.state.AuthEntryState
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Drives the first-launch intro and the "Welcome back" account picker. It records
 * non-secret identity only, and only for sessions the user chose to remember.
 */
class AuthEntryViewModel(
    private val store: AuthEntryStore,
    private val hasPersistedSession: () -> Boolean
) : ViewModel() {

    /** `null` until DataStore has produced its first value. */
    val entryState: StateFlow<AuthEntryState?> = combine(
        store.introSeen,
        store.accounts
    ) { introSeen, accounts -> AuthEntryState(introSeen, accounts) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun markIntroSeen() {
        viewModelScope.launch { store.markIntroSeen() }
    }

    /**
     * Saves the signed-in user for the picker, but only when the session itself was
     * persisted (Remember me or Google), so an unchecked box never leaves a trace.
     */
    fun rememberAccount(
        userId: String,
        email: String?,
        displayName: String?,
        avatarUrl: String?,
        usesGoogle: Boolean
    ) {
        if (email.isNullOrBlank() || !hasPersistedSession()) return
        viewModelScope.launch {
            store.upsertAccount(
                RememberedAccount(
                    userId = userId,
                    email = email,
                    displayName = displayName,
                    avatarUrl = avatarUrl,
                    usesGoogle = usesGoogle
                )
            )
        }
    }

    fun forgetAccount(userId: String) {
        viewModelScope.launch { store.removeAccount(userId) }
    }
}
