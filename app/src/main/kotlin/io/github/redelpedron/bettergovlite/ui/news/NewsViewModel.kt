package io.github.redelpedron.bettergovlite.ui.news

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.redelpedron.bettergovlite.data.ApiError
import io.github.redelpedron.bettergovlite.data.ApiException
import io.github.redelpedron.bettergovlite.data.News
import io.github.redelpedron.bettergovlite.data.apiCall
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** The news list: one category at a time, more pages on demand. */
class NewsViewModel(private val load: suspend (page: Int, categoryId: Int?) -> News.Page) : ViewModel() {

    data class State(
        val categoryId: Int? = null,
        val items: List<News.Item> = emptyList(),
        val page: Int = 0,
        val totalPages: Int = 1,
        val loading: Boolean = false,
        val error: ApiError? = null,
    ) {
        val canLoadMore: Boolean get() = !loading && error == null && page < totalPages
    }

    private val _state = MutableStateFlow(State())
    val state: StateFlow<State> = _state.asStateFlow()
    private var job: Job? = null

    init {
        loadMore()
    }

    fun select(categoryId: Int?) {
        if (categoryId == _state.value.categoryId && _state.value.items.isNotEmpty()) return
        job?.cancel()
        _state.value = State(categoryId = categoryId)
        loadMore()
    }

    fun retry() {
        _state.value = _state.value.copy(error = null)
        loadMore()
    }

    fun loadMore() {
        val s = _state.value
        if (s.loading || s.error != null || (s.page > 0 && s.page >= s.totalPages)) return
        _state.value = s.copy(loading = true)
        job = viewModelScope.launch {
            apiCall { load(s.page + 1, s.categoryId) }.fold(
                onSuccess = { p ->
                    val now = _state.value
                    _state.value = now.copy(
                        items = (now.items + p.items).distinctBy { it.id },
                        page = p.page,
                        totalPages = p.totalPages,
                        loading = false,
                    )
                },
                onFailure = { _state.value = _state.value.copy(loading = false, error = (it as ApiException).error) },
            )
        }
    }
}
