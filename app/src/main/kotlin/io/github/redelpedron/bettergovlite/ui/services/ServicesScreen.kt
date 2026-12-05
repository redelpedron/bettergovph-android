package io.github.redelpedron.bettergovlite.ui.services

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.redelpedron.bettergovlite.R
import io.github.redelpedron.bettergovlite.data.SearchResult
import io.github.redelpedron.bettergovlite.data.ServiceCategory
import io.github.redelpedron.bettergovlite.ui.common.Attribution
import io.github.redelpedron.bettergovlite.ui.common.ErrorBox
import io.github.redelpedron.bettergovlite.ui.common.Hint
import io.github.redelpedron.bettergovlite.ui.common.LoaderViewModel
import io.github.redelpedron.bettergovlite.ui.common.LoadingBox
import io.github.redelpedron.bettergovlite.ui.common.QueryViewModel
import io.github.redelpedron.bettergovlite.ui.common.SearchField
import io.github.redelpedron.bettergovlite.ui.common.UiState
import io.github.redelpedron.bettergovlite.ui.search.ResultList

/**
 * Services directory: categories first, then the services in one category,
 * like bettergov.ph/services. [services]'s filter is the chosen category
 * name, null while the category list shows.
 */
@Composable
fun ServicesScreen(
    categories: LoaderViewModel<List<ServiceCategory>>,
    services: QueryViewModel<String?, SearchResult>,
    modifier: Modifier = Modifier,
) {
    val category by services.filter.collectAsStateWithLifecycle()
    val current = category
    if (current == null) {
        CategoryList(categories, onPick = services::onFilterChange, modifier = modifier)
    } else {
        BackHandler { services.onFilterChange(null) }
        ServiceList(current, services, onBack = { services.onFilterChange(null) }, modifier = modifier)
    }
}

@Composable
private fun CategoryList(
    viewModel: LoaderViewModel<List<ServiceCategory>>,
    onPick: (String) -> Unit,
    modifier: Modifier,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    when (val s = state) {
        UiState.Idle, UiState.Loading -> LoadingBox(modifier)
        is UiState.Failure -> ErrorBox(s.error, viewModel::refresh, modifier)
        is UiState.Success -> LazyColumn(modifier.fillMaxSize()) {
            item {
                Text(
                    stringResource(R.string.services_title).uppercase(),
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            items(s.data, key = { it.name }) { c ->
                Row(
                    Modifier.fillMaxWidth().clickable { onPick(c.name) }.padding(horizontal = 16.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(c.name, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                    Text(
                        c.count.toString(),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
            }
            item { Attribution(source = null) }
        }
    }
}

@Composable
private fun ServiceList(
    category: String,
    viewModel: QueryViewModel<String?, SearchResult>,
    onBack: () -> Unit,
    modifier: Modifier,
) {
    val query by viewModel.query.collectAsStateWithLifecycle()
    val state by viewModel.results.collectAsStateWithLifecycle()
    Column(modifier.fillMaxSize()) {
        TextButton(onClick = onBack, modifier = Modifier.padding(start = 4.dp)) {
            Text("‹ " + stringResource(R.string.services_all))
        }
        Text(category, Modifier.padding(horizontal = 16.dp), style = MaterialTheme.typography.titleLarge)
        SearchField(query, viewModel::onQueryChange, stringResource(R.string.services_filter_hint))
        when (val s = state) {
            UiState.Idle, UiState.Loading -> LoadingBox()
            is UiState.Failure -> ErrorBox(s.error, onRetry = viewModel::retry)
            is UiState.Success ->
                if (s.data.isEmpty()) Hint(stringResource(R.string.search_no_results, query.trim())) else ResultList(s.data)
        }
    }
}
