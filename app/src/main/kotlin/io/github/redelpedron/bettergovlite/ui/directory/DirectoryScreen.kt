package io.github.redelpedron.bettergovlite.ui.directory

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.redelpedron.bettergovlite.R
import io.github.redelpedron.bettergovlite.data.DirectoryEntry
import io.github.redelpedron.bettergovlite.data.DirectoryFilter
import io.github.redelpedron.bettergovlite.ui.common.Attribution
import io.github.redelpedron.bettergovlite.ui.common.ErrorBox
import io.github.redelpedron.bettergovlite.ui.common.Hint
import io.github.redelpedron.bettergovlite.ui.common.LoadingBox
import io.github.redelpedron.bettergovlite.ui.common.QueryViewModel
import io.github.redelpedron.bettergovlite.ui.common.SearchField
import io.github.redelpedron.bettergovlite.ui.common.UiState
import io.github.redelpedron.bettergovlite.ui.common.openUrl

private val filterLabels = mapOf(
    DirectoryFilter.All to R.string.directory_all,
    DirectoryFilter.Departments to R.string.directory_departments,
    DirectoryFilter.Executive to R.string.directory_executive,
    DirectoryFilter.Websites to R.string.directory_websites,
)

@Composable
fun DirectoryScreen(viewModel: QueryViewModel<DirectoryFilter, DirectoryEntry>, modifier: Modifier = Modifier) {
    val query by viewModel.query.collectAsStateWithLifecycle()
    val filter by viewModel.filter.collectAsStateWithLifecycle()
    val state by viewModel.results.collectAsStateWithLifecycle()

    Column(modifier.fillMaxSize()) {
        SearchField(query, viewModel::onQueryChange, stringResource(R.string.directory_hint))
        Row(
            Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            DirectoryFilter.entries.forEach { f ->
                FilterChip(
                    selected = f == filter,
                    onClick = { viewModel.onFilterChange(f) },
                    label = { Text(stringResource(filterLabels.getValue(f))) },
                )
            }
        }
        when (val s = state) {
            UiState.Idle, UiState.Loading -> LoadingBox()
            is UiState.Failure -> ErrorBox(s.error, onRetry = viewModel::retry)
            is UiState.Success ->
                if (s.data.isEmpty()) {
                    Hint(stringResource(R.string.search_no_results, query.trim()))
                } else {
                    LazyColumn(Modifier.fillMaxSize()) {
                        items(s.data, key = { it.id }) { entry ->
                            EntryRow(entry)
                            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                        }
                        item { Attribution(source = null) }
                    }
                }
        }
    }
}

/** Tap to show contact details and actions. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EntryRow(entry: DirectoryEntry) {
    var expanded by rememberSaveable(entry.id) { mutableStateOf(false) }
    val context = LocalContext.current
    Column(
        Modifier.fillMaxWidth().clickable { expanded = !expanded }.animateContentSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        entry.kind?.let {
            Text(
                it.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(entry.title, style = MaterialTheme.typography.titleMedium)
        if (!expanded) return@Column

        entry.description?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
        entry.address?.let {
            Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            entry.phones.forEach { phone ->
                AssistChip(
                    onClick = { context.openUrl("tel:" + phone.filter { it.isDigit() || it == '+' }) },
                    label = { Text(phone) },
                )
            }
            entry.email?.let { email ->
                AssistChip(onClick = { context.openUrl("mailto:$email") }, label = { Text(email) })
            }
            entry.website?.let { site ->
                AssistChip(
                    onClick = { context.openUrl(site) },
                    label = { Text(stringResource(R.string.directory_website)) },
                )
            }
            AssistChip(
                onClick = { context.openUrl(entry.pageUrl) },
                label = { Text(stringResource(R.string.open_on_bettergov)) },
            )
        }
    }
}
