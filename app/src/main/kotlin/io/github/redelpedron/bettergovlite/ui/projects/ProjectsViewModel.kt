package io.github.redelpedron.bettergovlite.ui.projects

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.redelpedron.bettergovlite.data.BetterGovApi
import io.github.redelpedron.bettergovlite.data.Flood
import io.github.redelpedron.bettergovlite.data.FloodProject
import io.github.redelpedron.bettergovlite.data.apiCall
import io.github.redelpedron.bettergovlite.ui.common.UiState
import io.github.redelpedron.bettergovlite.ui.common.toUiState
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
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
 * The Projects tab: search plus the site's six filters drive both the list
 * and the statistics. With no search and no filter the statistics are the
 * bundled totals, so they show offline.
 */
class ProjectsViewModel(private val api: BetterGovApi, val lookups: Flood.Lookups) : ViewModel() {

    data class ListState(
        val items: List<FloodProject>,
        val total: Int,
        val loadingMore: Boolean = false,
        /** The last page failed to load; paging waits for a retry. */
        val pageFailed: Boolean = false,
    )

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    private val _filters = MutableStateFlow(Flood.Filters())
    val filters: StateFlow<Flood.Filters> = _filters.asStateFlow()

    private val _list = MutableStateFlow<UiState<ListState>>(UiState.Loading)
    val list: StateFlow<UiState<ListState>> = _list.asStateFlow()

    private val _stats = MutableStateFlow<UiState<Flood.Stats>>(UiState.Success(lookups.defaultStats))
    val stats: StateFlow<UiState<Flood.Stats>> = _stats.asStateFlow()

    private val retries = MutableStateFlow(0)
    private var moreJob: Job? = null

    init {
        viewModelScope.launch { observe() }
    }

    fun onQueryChange(value: String) {
        _query.value = value
    }

    fun setFilter(field: Flood.Field, value: String?) {
        _filters.value = _filters.value.with(field, value)
    }

    fun clearFilters() {
        _filters.value = Flood.Filters()
    }

    fun retry() {
        retries.value++
    }

    /** Loads the next page; after a failed page, only when [retry] is set. */
    fun loadMore(retry: Boolean = false) {
        val current = (_list.value as? UiState.Success)?.data ?: return
        if (current.loadingMore || current.items.size >= current.total || moreJob?.isActive == true) return
        if (current.pageFailed && !retry) return
        _list.value = UiState.Success(current.copy(loadingMore = true, pageFailed = false))
        val q = _query.value.trim()
        val f = _filters.value
        moreJob = viewModelScope.launch {
            val next = apiCall { api.floodSearch(q, f, offset = current.items.size) }.getOrNull()
            val now = (_list.value as? UiState.Success)?.data ?: return@launch
            _list.value = UiState.Success(
                when {
                    // A failed page keeps the list so far and offers a retry.
                    next == null -> now.copy(loadingMore = false, pageFailed = true)
                    // An empty page means the total was an estimate; stop paging there.
                    next.items.isEmpty() -> now.copy(loadingMore = false, total = now.items.size)
                    else -> now.copy(items = (now.items + next.items).distinctBy { it.id }, loadingMore = false)
                },
            )
        }
    }

    @OptIn(FlowPreview::class)
    private suspend fun observe() {
        combine(
            _query.map { it.trim() }.debounce(350).distinctUntilChanged(),
            _filters,
            retries,
        ) { q, f, _ -> q to f }.collectLatest { (q, f) ->
            moreJob?.cancel()
            _list.value = UiState.Loading
            val unfiltered = q.isEmpty() && !f.active
            _stats.value = if (unfiltered) UiState.Success(lookups.defaultStats) else UiState.Loading
            coroutineScope {
                launch {
                    _list.value = apiCall { api.floodSearch(q, f) }.map { ListState(it.items, it.total) }.toUiState()
                }
                if (!unfiltered) {
                    launch {
                        _stats.value = apiCall { api.floodStats(q, f) }.toUiState()
                    }
                }
            }
        }
    }
}
