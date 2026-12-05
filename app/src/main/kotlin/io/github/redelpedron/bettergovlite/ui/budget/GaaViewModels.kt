package io.github.redelpedron.bettergovlite.ui.budget

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.redelpedron.bettergovlite.data.ApiError
import io.github.redelpedron.bettergovlite.data.BetterGovApi
import io.github.redelpedron.bettergovlite.data.Budget
import io.github.redelpedron.bettergovlite.data.apiCall
import io.github.redelpedron.bettergovlite.data.apiError
import io.github.redelpedron.bettergovlite.ui.common.UiState
import io.github.redelpedron.bettergovlite.ui.common.toUiState
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/** The enacted budgets overview: one fiscal year's national total and departments, and the seven-year trend. */
class GaaViewModel(private val api: BetterGovApi) : ViewModel() {

    private val _year = MutableStateFlow(Budget.GAA_YEARS.last())
    val year: StateFlow<Int> = _year.asStateFlow()

    private val _snapshot = MutableStateFlow<UiState<Budget.GaaYearSnapshot>>(UiState.Loading)
    val snapshot: StateFlow<UiState<Budget.GaaYearSnapshot>> = _snapshot.asStateFlow()

    private val _national = MutableStateFlow<UiState<List<Budget.GaaYearTotal>>>(UiState.Loading)
    val national: StateFlow<UiState<List<Budget.GaaYearTotal>>> = _national.asStateFlow()

    private val cache = mutableMapOf<Int, Budget.GaaYearSnapshot>()
    private var job: Job? = null

    init {
        loadYear()
        loadNational()
    }

    fun selectYear(y: Int) {
        if (y == _year.value) return
        _year.value = y
        loadYear()
    }

    fun retry() {
        loadYear()
        if (_national.value is UiState.Failure) loadNational()
    }

    private fun loadNational() {
        viewModelScope.launch { _national.value = apiCall { api.gaaNational() }.toUiState() }
    }

    private fun loadYear() {
        val y = _year.value
        cache[y]?.let { _snapshot.value = UiState.Success(it); return }
        job?.cancel()
        _snapshot.value = UiState.Loading
        job = viewModelScope.launch {
            _snapshot.value = apiCall { api.gaaYear(y) }.onSuccess { cache[y] = it }.toUiState()
        }
    }
}

/** One department: its detail, and its programs for a year, filtered and paged. */
class GaaDepartmentViewModel(private val api: BetterGovApi, private val id: String, startYear: Int) : ViewModel() {

    private val _detail = MutableStateFlow<UiState<Budget.GaaDepartment>>(UiState.Loading)
    val detail: StateFlow<UiState<Budget.GaaDepartment>> = _detail.asStateFlow()

    private val _year = MutableStateFlow(startYear)
    val year: StateFlow<Int> = _year.asStateFlow()

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    data class Programs(
        val items: List<Budget.GaaProgram> = emptyList(),
        val matched: Long? = null,
        val matchedAmount: Long? = null,
        val next: String? = null,
        val loading: Boolean = true,
        val error: ApiError? = null,
    )

    private val _programs = MutableStateFlow(Programs())
    val programs: StateFlow<Programs> = _programs.asStateFlow()

    private var pageJob: Job? = null

    init {
        loadDetail()
        viewModelScope.launch { observe() }
    }

    fun loadDetail() {
        _detail.value = UiState.Loading
        viewModelScope.launch { _detail.value = apiCall { api.gaaDepartment(id) }.toUiState() }
    }

    fun selectYear(y: Int) {
        _year.value = y
    }

    fun onQueryChange(q: String) {
        _query.value = q
    }

    @OptIn(FlowPreview::class)
    private suspend fun observe() {
        kotlinx.coroutines.flow.combine(_year, _query.map { it.trim() }.debounce(350).distinctUntilChanged()) { y, q -> y to q }
            .collectLatest { (y, q) -> firstPage(y, q) }
    }

    private fun firstPage(y: Int, q: String) {
        pageJob?.cancel()
        _programs.value = Programs()
        pageJob = viewModelScope.launch {
            apiCall { api.gaaPrograms(id, y, q, null) }
                .onSuccess { _programs.value = Programs(it.items, it.matched, it.matchedAmount, it.next, loading = false) }
                .onFailure { _programs.value = Programs(loading = false, error = it.apiError) }
        }
    }

    /** The next page, when there is one and none is loading. */
    fun loadMore() {
        val p = _programs.value
        val cursor = p.next ?: return
        if (p.loading) return
        _programs.value = p.copy(loading = true, error = null)
        pageJob = viewModelScope.launch {
            apiCall { api.gaaPrograms(id, _year.value, _query.value, cursor) }
                .onSuccess { page -> _programs.value = p.copy(items = p.items + page.items, next = page.next, loading = false) }
                .onFailure { _programs.value = p.copy(loading = false, error = it.apiError) }
        }
    }

    fun retryPrograms() {
        if (_programs.value.items.isEmpty()) firstPage(_year.value, _query.value.trim()) else loadMore()
    }
}
