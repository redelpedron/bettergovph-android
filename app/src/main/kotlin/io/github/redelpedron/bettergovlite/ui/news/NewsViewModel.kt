package io.github.redelpedron.bettergovlite.ui.news

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.redelpedron.bettergovlite.data.ApiError
import io.github.redelpedron.bettergovlite.data.News
import io.github.redelpedron.bettergovlite.data.Special
import io.github.redelpedron.bettergovlite.data.apiCall
import io.github.redelpedron.bettergovlite.data.apiError
import io.github.redelpedron.bettergovlite.ui.common.UiState
import io.github.redelpedron.bettergovlite.ui.common.toUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** The news list (one category at a time, more pages on demand) and the open article. */
class NewsViewModel(
    private val load: suspend (page: Int, categoryId: Int?, force: Boolean) -> Special.Snapshot<News.Page>,
    private val loadArticle: suspend (id: Int) -> News.Item,
) : ViewModel() {

    data class State(
        val categoryId: Int? = null,
        val items: List<News.Item> = emptyList(),
        val page: Int = 0,
        val totalPages: Int = 1,
        val loading: Boolean = false,
        val error: ApiError? = null,
        /** When the first page is a kept copy rather than live: its status and date. */
        val kept: Special.Snapshot<Unit>? = null,
        val refreshing: Boolean = false,
    ) {
        val canLoadMore: Boolean get() = !loading && error == null && page < totalPages
    }

    /** An article ready to show: its body cleaned once, off the main thread. */
    data class Article(val item: News.Item, val html: String, val minutes: Int)

    data class OpenArticle(val id: Int, val state: UiState<Article>)

    private val _article = MutableStateFlow<OpenArticle?>(null)
    val article: StateFlow<OpenArticle?> = _article.asStateFlow()
    private var articleJob: Job? = null

    /** Loads article [id], unless it is already shown or loading. One article is kept at a time. */
    fun openArticle(id: Int) {
        val now = _article.value
        if (now != null && now.id == id && now.state !is UiState.Failure) return
        articleJob?.cancel()
        _article.value = OpenArticle(id, UiState.Loading)
        articleJob = viewModelScope.launch {
            val result = apiCall {
                val item = loadArticle(id)
                withContext(Dispatchers.Default) {
                    val html = News.cleanHtml(item.body)
                    Article(item, html, News.readingMinutes(html))
                }
            }
            _article.value = OpenArticle(id, result.toUiState())
        }
    }

    fun retryArticle() {
        _article.value?.id?.let { id ->
            _article.value = null
            openArticle(id)
        }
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

    /**
     * Pull to refresh: page one again, live. The list shown stays until it
     * arrives, and stays if it fails.
     */
    fun refresh() {
        val s = _state.value
        if (s.items.isEmpty()) {
            retry()
            return
        }
        job?.cancel()
        _state.value = s.copy(refreshing = true, loading = false)
        job = viewModelScope.launch {
            apiCall { load(1, s.categoryId, true) }.fold(
                onSuccess = { snap ->
                    _state.value = State(
                        categoryId = s.categoryId,
                        items = snap.value.items,
                        page = snap.value.page,
                        totalPages = snap.value.totalPages,
                        kept = snap.takeIf { it.status != Special.Status.Live }?.let { Special.Snapshot(Unit, it.fetchedAt, it.status) },
                    )
                },
                onFailure = { _state.value = _state.value.copy(refreshing = false) },
            )
        }
    }

    fun loadMore() {
        val s = _state.value
        if (s.loading || s.error != null || (s.page > 0 && s.page >= s.totalPages)) return
        _state.value = s.copy(loading = true)
        job = viewModelScope.launch {
            apiCall { load(s.page + 1, s.categoryId, false) }.fold(
                onSuccess = { snap ->
                    val p = snap.value
                    val now = _state.value
                    _state.value = now.copy(
                        items = (now.items + p.items).distinctBy { it.id },
                        page = p.page,
                        totalPages = p.totalPages,
                        loading = false,
                        kept = if (s.page == 0 && snap.status != Special.Status.Live) Special.Snapshot(Unit, snap.fetchedAt, snap.status) else now.kept,
                    )
                },
                onFailure = { _state.value = _state.value.copy(loading = false, error = it.apiError) },
            )
        }
    }
}
