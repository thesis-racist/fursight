package com.thesis.fursight.core.ui

/**
 * A generic sealed class representing the state of an asynchronous operation.
 * Used uniformly across all features for loading, success, and error states.
 *
 * @param T The type of data emitted on success
 */
sealed class UiState<out T> {
    /** Loading state — operation is in progress */
    data object Loading : UiState<Nothing>()

    /** Success state — operation completed with [data] */
    data class Success<T>(val data: T) : UiState<T>()

    /** Error state — operation failed with [message] and optional [throwable] */
    data class Error(val message: String, val throwable: Throwable? = null) : UiState<Nothing>()
}