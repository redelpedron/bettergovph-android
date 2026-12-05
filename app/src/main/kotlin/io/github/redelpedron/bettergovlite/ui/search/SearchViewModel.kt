package io.github.redelpedron.bettergovlite.ui.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.redelpedron.bettergovlite.data.ApiException
import io.github.redelpedron.bettergovlite.data.BetterGovApi
import io.github.redelpedron.bettergovlite.data.SearchResult
import io.github.redelpedron.bettergovlite.data.apiCall
import io.github.redelpedron.bettergovlite.ui.common.UiState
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

class SearchViewModel(private val api: BetterGovApi) : ViewModel() {

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    private val _results = MutableStateFlow<UiState<List<SearchResult>>>(UiState.Idle)
    val results: StateFlow<UiState<List<SearchResult>>> = _results.asStateFlow()

    private val retries = MutableStateFlow(0)

    init {
        viewModelScope.launch { observeQuery() }
    }

    fun onQueryChange(value: String) {
        _query.value = value
    }

    fun retry() {
        retries.value++
    }

    // Debounced so typing doesn't spend the Worker's 120 requests per minute.
    @OptIn(FlowPreview::class)
    private suspend fun observeQuery() {
        combine(
            _query.map { it.trim() }.debounce(350).distinctUntilChanged(),
            retries,
        ) { q, _ -> q }.collectLatest { q ->
            if (q.length < 2) {
                _results.value = UiState.Idle
                return@collectLatest
            }
            _results.value = UiState.Loading
            _results.value = apiCall { api.search(q) }.fold(
                onSuccess = { UiState.Success(it) },
                onFailure = { UiState.Failure((it as ApiException).error) },
            )
        }
    }
}
