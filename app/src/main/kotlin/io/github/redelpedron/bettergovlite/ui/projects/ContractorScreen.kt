package io.github.redelpedron.bettergovlite.ui.projects

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import io.github.redelpedron.bettergovlite.R
import io.github.redelpedron.bettergovlite.data.ApiException
import io.github.redelpedron.bettergovlite.data.BetterGovApi
import io.github.redelpedron.bettergovlite.data.DirItem
import io.github.redelpedron.bettergovlite.data.Flood
import io.github.redelpedron.bettergovlite.data.FloodProject
import io.github.redelpedron.bettergovlite.data.OfflineDirectory
import io.github.redelpedron.bettergovlite.data.SearchHitMapper
import io.github.redelpedron.bettergovlite.data.apiCall
import io.github.redelpedron.bettergovlite.ui.common.Attribution
import io.github.redelpedron.bettergovlite.ui.common.DirItemBody
import io.github.redelpedron.bettergovlite.ui.common.ErrorBox
import io.github.redelpedron.bettergovlite.ui.common.LoadingBox
import io.github.redelpedron.bettergovlite.ui.common.UiState
import io.github.redelpedron.bettergovlite.ui.common.openUrl
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** One contractor: its profile from the contractors index and all its flood control projects. */
class ContractorViewModel(private val api: BetterGovApi, private val name: String) : ViewModel() {

    data class Data(val profile: DirItem?, val projects: List<FloodProject>)

    private val _state = MutableStateFlow<UiState<Data>>(UiState.Loading)
    val state: StateFlow<UiState<Data>> = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        _state.value = UiState.Loading
        viewModelScope.launch {
            _state.value = apiCall {
                coroutineScope {
                    // A missing profile is normal; only the project list is required.
                    val profile = async { runCatching { api.contractorProfile(name) }.getOrNull() }
                    val projects = async { api.contractorProjects(name) }
                    Data(profile.await()?.let(::profileItem), projects.await())
                }
            }.fold(
                onSuccess = { UiState.Success(it) },
                onFailure = { UiState.Failure((it as ApiException).error) },
            )
        }
    }

    private fun profileItem(o: kotlinx.serialization.json.JsonObject): DirItem {
        // Show the fields the site shows on a contractor page.
        val keep = listOf("description", "address", "phone", "email", "website", "key_personnel", "sec_registration", "license")
        val item = OfflineDirectory.toItem(kotlinx.serialization.json.JsonObject(o.filterKeys { it in keep }))
        return item.copy(title = null)
    }
}

private enum class Sort(val label: Int) { Cost(R.string.projects_sort_cost), Year(R.string.projects_sort_year), Name(R.string.projects_sort_name) }

@Composable
fun ContractorScreen(name: String, vm: ContractorViewModel, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val state by vm.state.collectAsStateWithLifecycle()
    var sort by rememberSaveable { mutableIntStateOf(0) }

    Column(modifier.fillMaxSize()) {
        TextButton(onClick = onBack, Modifier.padding(horizontal = 4.dp)) { Text("‹ " + stringResource(R.string.projects_tab_contractors)) }
        Text(name, Modifier.padding(horizontal = 16.dp), style = MaterialTheme.typography.titleMedium)
        when (val s = state) {
            UiState.Idle, UiState.Loading -> LoadingBox()
            is UiState.Failure -> ErrorBox(s.error, vm::refresh)
            is UiState.Success -> {
                val d = s.data
                val total = remember(d) { d.projects.sumOf { it.cost ?: 0.0 } }
                val sorted = remember(d, sort) {
                    when (Sort.entries[sort]) {
                        Sort.Cost -> d.projects.sortedByDescending { it.cost ?: 0.0 }
                        Sort.Year -> d.projects.sortedByDescending { it.year.orEmpty() }
                        Sort.Name -> d.projects.sortedBy { it.description.lowercase() }
                    }
                }
                LazyColumn(
                    Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item {
                        Text(
                            stringResource(R.string.projects_contractor_totals, d.projects.size, pesos(total)),
                            Modifier.padding(horizontal = 4.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    d.profile?.takeIf { it.fields.isNotEmpty() || it.groups.isNotEmpty() }?.let { p ->
                        item { Column(Modifier.padding(horizontal = 4.dp)) { DirItemBody(p) } }
                    }
                    item {
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Sort.entries.forEachIndexed { i, o ->
                                FilterChip(sort == i, { sort = i }, label = { Text(stringResource(o.label)) })
                            }
                        }
                    }
                    items(sorted, key = { it.id }) { ProjectCard(it) }
                    item {
                        TextButton(onClick = {
                            context.openUrl(SearchHitMapper.SITE + "/flood-control-projects/contractors/" + Flood.slug(name))
                        }) { Text(stringResource(R.string.projects_open_site)) }
                        Attribution(stringResource(R.string.projects_source))
                    }
                }
            }
        }
    }
}
