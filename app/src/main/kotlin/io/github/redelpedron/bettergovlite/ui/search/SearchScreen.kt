package io.github.redelpedron.bettergovlite.ui.search

import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.redelpedron.bettergovlite.R
import io.github.redelpedron.bettergovlite.data.SearchResult
import io.github.redelpedron.bettergovlite.ui.common.Attribution
import io.github.redelpedron.bettergovlite.ui.common.ErrorBox
import io.github.redelpedron.bettergovlite.ui.common.Hint
import io.github.redelpedron.bettergovlite.ui.common.LoadingBox
import io.github.redelpedron.bettergovlite.ui.common.QueryViewModel
import io.github.redelpedron.bettergovlite.ui.common.SearchField
import io.github.redelpedron.bettergovlite.ui.common.TypeFlag
import io.github.redelpedron.bettergovlite.ui.common.UiState
import io.github.redelpedron.bettergovlite.ui.common.openUrl
import io.github.redelpedron.bettergovlite.ui.common.HeroList
import io.github.redelpedron.bettergovlite.ui.common.loadingRow
import io.github.redelpedron.bettergovlite.ui.common.errorRow

@Composable
fun SearchScreen(viewModel: QueryViewModel<Unit, SearchResult>, modifier: Modifier = Modifier) {
    val query by viewModel.query.collectAsStateWithLifecycle()
    val state by viewModel.results.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val prompt = stringResource(R.string.search_empty_prompt)
    HeroList(modifier = modifier, hero = { SearchField(query, viewModel::onQueryChange, stringResource(R.string.search_hint)) }) {
        queryResults(state, query, viewModel::retry, prompt) { context.openUrl(it.url) }
    }
}

/**
 * A search's results as list rows: a prompt while idle, a spinner, a retry,
 * "no results", or the rows with the credit line.
 */
fun LazyListScope.queryResults(
    state: UiState<List<SearchResult>>,
    query: String,
    retry: () -> Unit,
    idlePrompt: String?,
    open: (SearchResult) -> Unit,
) {
    when (state) {
        UiState.Idle -> if (idlePrompt != null) item { Hint(idlePrompt) }
        UiState.Loading -> loadingRow(compact = true)
        is UiState.Failure -> errorRow(state.error, retry, compact = true)
        is UiState.Success ->
            if (state.data.isEmpty()) {
                item { Hint(stringResource(R.string.search_no_results, query.trim())) }
            } else {
                items(state.data, key = { it.id }) { result ->
                    ResultRow(result, onClick = { open(result) })
                    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                }
                item { Attribution(source = null) }
            }
    }
}

@Composable
private fun ResultRow(result: SearchResult, onClick: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            result.typeLabel?.let { TypeFlag(it) }
            result.category?.let {
                Text(
                    it.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Text(result.title, style = MaterialTheme.typography.titleMedium)
        result.description?.let {
            Text(
                it,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            result.url.removePrefix("https://"),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
