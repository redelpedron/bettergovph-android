package io.github.redelpedron.bettergovlite.ui.search

import androidx.compose.foundation.layout.heightIn
import io.github.redelpedron.bettergovlite.ui.theme.Eyebrow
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
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.painterResource
import io.github.redelpedron.bettergovlite.data.Guide
import io.github.redelpedron.bettergovlite.data.LocalSearch
import io.github.redelpedron.bettergovlite.data.OfflineDirectory
import io.github.redelpedron.bettergovlite.data.RecentSearches
import io.github.redelpedron.bettergovlite.ui.common.Pill
import io.github.redelpedron.bettergovlite.ui.common.PillRow
import io.github.redelpedron.bettergovlite.ui.common.SectionHeader
import io.github.redelpedron.bettergovlite.ui.common.SubPageBack
import io.github.redelpedron.bettergovlite.ui.common.rememberOffline
import io.github.redelpedron.bettergovlite.ui.government.PERSON_SECTIONS
import io.github.redelpedron.bettergovlite.ui.government.RecordDetail
import io.github.redelpedron.bettergovlite.ui.guides.GuideDetail
import io.github.redelpedron.bettergovlite.ui.hotlines.HotlineRow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun SearchScreen(
    viewModel: QueryViewModel<Unit, SearchResult>,
    onHolidays: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val query by viewModel.query.collectAsStateWithLifecycle()
    val state by viewModel.results.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val recentStore = remember { RecentSearches(context) }
    var recent by remember { mutableStateOf(recentStore.load()) }
    fun keep(q: String) { recent = recentStore.add(q) }

    // The bundled data, indexed once off the main thread; search works from it
    // at once and offline, before and beside the online results.
    val bundled = rememberOffline {
        val directory = directory()
        Bundled(LocalSearch(hotlines(), directory, guides(), holidays()), directory, guides())
    }
    val data = (bundled as? UiState.Success)?.data
    val local by produceState<LocalSearch.Results?>(null, data, query) {
        value = data?.let { d -> withContext(Dispatchers.Default) { d.index.search(query) } }
    }

    // A hit opens over the results; Back returns to them.
    var recordId by rememberSaveable { mutableStateOf<String?>(null) }
    var guideId by rememberSaveable { mutableStateOf<String?>(null) }
    val pages = rememberSaveableStateHolder()
    val record = recordId?.let { id -> data?.directory?.firstNotNullOfOrNull { s -> s.records.firstOrNull { it.id == id } } }
    val guide = guideId?.let { id -> data?.guides?.firstOrNull { it.id == id } }
    if (record != null) {
        SubPageBack { recordId = null }
        val person = data?.directory.orEmpty().any { s -> s.id in PERSON_SECTIONS && s.records.any { it.id == record.id } }
        pages.SaveableStateProvider("record-" + record.id) { RecordDetail(record, person, modifier) }
        return
    }
    if (guide != null) {
        SubPageBack { guideId = null }
        pages.SaveableStateProvider("guide-" + guide.id) { GuideDetail(guide, modifier) }
        return
    }

    val prompt = stringResource(R.string.search_empty_prompt)
    pages.SaveableStateProvider("results") {
        HeroList(
            modifier = modifier,
            hero = {
                SearchField(query, viewModel::onQueryChange, stringResource(R.string.search_try), label = stringResource(R.string.search_hint), onSearch = ::keep)
                if (query.isBlank() && recent.isNotEmpty()) {
                    PillRow {
                        recent.forEach { r -> Pill(r) { viewModel.onQueryChange(r) } }
                        Pill(stringResource(R.string.search_recent_clear), icon = R.drawable.ic_close) {
                            recentStore.clear()
                            recent = emptyList()
                        }
                    }
                }
            },
        ) {
            local?.takeIf { it.query == query && !it.isEmpty }?.let { r ->
                localResults(
                    r,
                    open = { hit ->
                        keep(query)
                        when (val t = hit.target) {
                            is LocalSearch.Target.Record -> recordId = t.id
                            is LocalSearch.Target.Guide -> guideId = t.id
                            is LocalSearch.Target.Holiday -> onHolidays()
                            is LocalSearch.Target.Hotline -> Unit
                        }
                    },
                    call = { uri ->
                        keep(query)
                        context.openUrl(uri)
                    },
                )
                item(key = "__online__") { SectionHeader(stringResource(R.string.search_online)) }
            }
            queryResults(state, query, viewModel::retry, prompt) {
                keep(query)
                context.openUrl(it.url)
            }
        }
    }
}

/** The bundled data search reads, loaded together. */
private class Bundled(
    val index: LocalSearch,
    val directory: List<OfflineDirectory.Section>,
    val guides: List<Guide>,
)

/** Local hits, one blue strip per kind; hotlines carry their call buttons inline. */
private fun LazyListScope.localResults(
    results: LocalSearch.Results,
    open: (LocalSearch.Hit) -> Unit,
    call: (String) -> Unit,
) {
    LocalSearch.Kind.entries.forEach { kind ->
        val hits = results.hits[kind].orEmpty()
        if (hits.isEmpty()) return@forEach
        item(key = "kind-" + kind.name) {
            SectionHeader(
                stringResource(
                    when (kind) {
                        LocalSearch.Kind.Hotline -> R.string.search_kind_hotlines
                        LocalSearch.Kind.Office -> R.string.search_kind_offices
                        LocalSearch.Kind.Guide -> R.string.search_kind_guides
                        LocalSearch.Kind.Holiday -> R.string.search_kind_holidays
                    },
                ),
                alert = kind == LocalSearch.Kind.Hotline,
            )
        }
        items(hits, key = { kind.name + ":" + it.target.toString() + it.title }) { hit ->
            val target = hit.target
            if (target is LocalSearch.Target.Hotline) {
                HotlineRow(target.entry, call)
            } else {
                LocalRow(hit) { open(hit) }
            }
            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
        }
    }
}

@Composable
private fun LocalRow(hit: LocalSearch.Hit, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(hit.title, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
            hit.subtitle?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Icon(
            painterResource(R.drawable.ic_chevron_right),
            contentDescription = null,
            Modifier.size(20.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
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
                    style = Eyebrow,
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
