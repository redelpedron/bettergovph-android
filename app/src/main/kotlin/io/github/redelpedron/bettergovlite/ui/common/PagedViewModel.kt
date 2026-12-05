package io.github.redelpedron.bettergovlite.ui.common

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.redelpedron.bettergovlite.data.ApiError
import io.github.redelpedron.bettergovlite.data.apiCall
import io.github.redelpedron.bettergovlite.data.apiError
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/** One page of an offset-paged list, with the extra the screen shows over it (totals, disclaimers). */
data class Page<T, X>(val items: List<T>, val total: Long?, val nextOffset: Int?, val extra: X)

/**
 * A searchable, filtered list loaded a page at a time by offset. Typing is
 * debounced; a new query or filter starts again from the first page.
 */
class PagedViewModel<F, T, X>(
    initialFilter: F,
    private val load: suspend (query: String, filter: F, offset: Int) -> Page<T, X>,
) : ViewModel() {

    data class State<T, X>(
        val items: List<T> = emptyList(),
        val total: Long? = null,
        val next: Int? = null,
        val extra: X? = null,
        val loading: Boolean = true,
        val error: ApiError? = null,
    )

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    private val _filter = MutableStateFlow(initialFilter)
    val filter: StateFlow<F> = _filter.asStateFlow()

    private val _state = MutableStateFlow(State<T, X>())
    val state: StateFlow<State<T, X>> = _state.asStateFlow()

    private var job: Job? = null

    init {
        viewModelScope.launch { observe() }
    }

    fun onQueryChange(q: String) {
        _query.value = q
    }

    fun onFilterChange(f: F) {
        _filter.value = f
    }

    @OptIn(FlowPreview::class)
    private suspend fun observe() {
        combine(_query.map { it.trim() }.debounce(350).distinctUntilChanged(), _filter) { q, f -> q to f }
            .collectLatest { (q, f) -> first(q, f) }
    }

    private fun first(q: String, f: F) {
        job?.cancel()
        _state.value = State()
        job = viewModelScope.launch {
            apiCall { load(q, f, 0) }
                .onSuccess { _state.value = State(it.items, it.total, it.nextOffset, it.extra, loading = false) }
                .onFailure { _state.value = State(loading = false, error = it.apiError) }
        }
    }

    /** The next page, when there is one and none is loading. */
    fun loadMore() {
        val s = _state.value
        val offset = s.next ?: return
        if (s.loading) return
        _state.value = s.copy(loading = true, error = null)
        job = viewModelScope.launch {
            apiCall { load(_query.value.trim(), _filter.value, offset) }
                .onSuccess { _state.value = s.copy(items = s.items + it.items, next = it.nextOffset, loading = false, error = null) }
                .onFailure { _state.value = s.copy(loading = false, error = it.apiError) }
        }
    }

    fun retry() {
        if (_state.value.items.isEmpty()) first(_query.value.trim(), _filter.value) else loadMore()
    }
}
