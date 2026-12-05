package io.github.redelpedron.govinfo.ui.common

import io.github.redelpedron.govinfo.data.ApiError

sealed interface UiState<out T> {
    data object Idle : UiState<Nothing>
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Failure(val error: ApiError) : UiState<Nothing>
}
