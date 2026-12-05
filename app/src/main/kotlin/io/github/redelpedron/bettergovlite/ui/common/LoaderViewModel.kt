package io.github.redelpedron.bettergovlite.ui.common

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.redelpedron.bettergovlite.data.apiCall
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Loads one resource on first use and again on refresh. [reload], when
 * given, is what pull to refresh runs (for example skipping a fresh kept
 * copy); it defaults to [load].
 */
class LoaderViewModel<T>(private val reload: (suspend () -> T)? = null, private val load: suspend () -> T) : ViewModel() {

    private val _state = MutableStateFlow<UiState<T>>(UiState.Loading)
    val state: StateFlow<UiState<T>> = _state.asStateFlow()

    private val _refreshing = MutableStateFlow(false)

    /** True while a pull to refresh runs over data already shown. */
    val refreshing: StateFlow<Boolean> = _refreshing.asStateFlow()

    private var job: Job? = null

    init {
        refresh()
    }

    /**
     * Pull to refresh: the shown data stays while the new copy loads, and
     * stays if it fails. With nothing shown yet, it is a plain [refresh].
     */
    fun pullRefresh() {
        if (_state.value !is UiState.Success) {
            refresh()
            return
        }
        job?.cancel()
        _refreshing.value = true
        job = viewModelScope.launch {
            try {
                val result = apiCall { (reload ?: load)() }.toUiState()
                if (result is UiState.Success) _state.value = result
            } finally {
                _refreshing.value = false
            }
        }
    }

    fun refresh() {
        job?.cancel()
        _state.value = UiState.Loading
        job = viewModelScope.launch {
            _state.value = apiCall { load() }.toUiState()
        }
    }
}
