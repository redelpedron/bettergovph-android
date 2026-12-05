package io.github.redelpedron.bettergovlite.ui.common

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.redelpedron.bettergovlite.data.ApiException
import io.github.redelpedron.bettergovlite.data.apiCall
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/**
 * A list driven by a search box and an optional filter [F].
 *
 * Typing is debounced so it doesn't spend BetterGov.ph's 120 requests a
 * minute. Queries shorter than [minLength] show [UiState.Idle], unless the
 * screen lists everything for an empty query ([minLength] = 0).
 */
class QueryViewModel<F, T>(
    initialFilter: F,
    private val minLength: Int,
    private val load: suspend (query: String, filter: F) -> List<T>,
) : ViewModel() {

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    private val _filter = MutableStateFlow(initialFilter)
    val filter: StateFlow<F> = _filter.asStateFlow()

    private val _results = MutableStateFlow<UiState<List<T>>>(UiState.Idle)
    val results: StateFlow<UiState<List<T>>> = _results.asStateFlow()

    private val retries = MutableStateFlow(0)

    init {
        viewModelScope.launch { observe() }
    }

    fun onQueryChange(value: String) {
        _query.value = value
    }

    fun onFilterChange(value: F) {
        _filter.value = value
    }

    fun retry() {
        retries.value++
    }

    @OptIn(FlowPreview::class)
    private suspend fun observe() {
        combine(
            _query.map { it.trim() }.debounce(350).distinctUntilChanged(),
            _filter,
            retries,
        ) { q, f, _ -> q to f }.collectLatest { (q, f) ->
            if (q.length < minLength) {
                _results.value = UiState.Idle
                return@collectLatest
            }
            _results.value = UiState.Loading
            _results.value = apiCall { load(q, f) }.fold(
                onSuccess = { UiState.Success(it) },
                onFailure = { UiState.Failure((it as ApiException).error) },
            )
        }
    }
}
