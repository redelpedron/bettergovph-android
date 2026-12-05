package io.github.redelpedron.bettergovlite.ui.common

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.redelpedron.bettergovlite.data.ApiException
import io.github.redelpedron.bettergovlite.data.apiCall
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Loads one resource on first use and again on refresh. */
class LoaderViewModel<T>(private val load: suspend () -> T) : ViewModel() {

    private val _state = MutableStateFlow<UiState<T>>(UiState.Loading)
    val state: StateFlow<UiState<T>> = _state.asStateFlow()

    private var job: Job? = null

    init {
        refresh()
    }

    fun refresh() {
        job?.cancel()
        _state.value = UiState.Loading
        job = viewModelScope.launch {
            _state.value = apiCall { load() }.fold(
                onSuccess = { UiState.Success(it) },
                onFailure = { UiState.Failure((it as ApiException).error) },
            )
        }
    }
}
