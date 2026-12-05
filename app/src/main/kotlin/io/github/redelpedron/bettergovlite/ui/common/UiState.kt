package io.github.redelpedron.bettergovlite.ui.common

import io.github.redelpedron.bettergovlite.data.ApiError

sealed interface UiState<out T> {
    data object Idle : UiState<Nothing>
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Failure(val error: ApiError) : UiState<Nothing>
}
