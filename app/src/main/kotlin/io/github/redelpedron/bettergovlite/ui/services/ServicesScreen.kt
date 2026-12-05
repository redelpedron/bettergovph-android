package io.github.redelpedron.bettergovlite.ui.services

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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.redelpedron.bettergovlite.R
import io.github.redelpedron.bettergovlite.data.Guide
import io.github.redelpedron.bettergovlite.data.SearchResult
import io.github.redelpedron.bettergovlite.data.ServiceCategory
import io.github.redelpedron.bettergovlite.ui.common.Attribution
import io.github.redelpedron.bettergovlite.ui.common.ErrorBox
import io.github.redelpedron.bettergovlite.ui.common.Hint
import io.github.redelpedron.bettergovlite.ui.common.LoaderViewModel
import io.github.redelpedron.bettergovlite.ui.common.LoadingBox
import io.github.redelpedron.bettergovlite.ui.common.QueryViewModel
import io.github.redelpedron.bettergovlite.ui.common.HeroList
import io.github.redelpedron.bettergovlite.ui.common.SectionHeader
import io.github.redelpedron.bettergovlite.ui.common.Pill
import io.github.redelpedron.bettergovlite.ui.common.PillRow
import io.github.redelpedron.bettergovlite.ui.common.SearchField
import io.github.redelpedron.bettergovlite.ui.common.UiState
import io.github.redelpedron.bettergovlite.ui.common.rememberOffline
import io.github.redelpedron.bettergovlite.ui.guides.GuideDetail
import io.github.redelpedron.bettergovlite.ui.guides.GuideRow
import io.github.redelpedron.bettergovlite.ui.search.queryResults
import io.github.redelpedron.bettergovlite.ui.common.openUrl
import io.github.redelpedron.bettergovlite.ui.common.SubPageBack
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import io.github.redelpedron.bettergovlite.ui.common.loadingRow
import io.github.redelpedron.bettergovlite.ui.common.errorRow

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
    val guides = (rememberOffline { this.guides() } as? UiState.Success)?.data.orEmpty()
    var guideId by rememberSaveable { mutableStateOf<String?>(null) }
    val guide = guides.firstOrNull { it.id == guideId }
    val pages = rememberSaveableStateHolder()
    if (guide != null) {
        SubPageBack { guideId = null }
        pages.SaveableStateProvider("guide-" + guide.id) { GuideDetail(guide, modifier = modifier) }
    } else if (current == null) {
        pages.SaveableStateProvider("categories") {
            CategoryList(categories, guides, onGuide = { guideId = it }, onPick = services::onFilterChange, modifier = modifier)
        }
    } else {
        SubPageBack { services.onFilterChange(null) }
        pages.SaveableStateProvider("category-$current") { ServiceList(current, services, modifier = modifier) }
    }
}

@Composable
private fun CategoryList(
    viewModel: LoaderViewModel<List<ServiceCategory>>,
    guides: List<Guide>,
    onGuide: (String) -> Unit,
    onPick: (String) -> Unit,
    modifier: Modifier,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    // Guides are bundled, so they show even when the service list can't load.
    HeroList(
        stringResource(R.string.services_hero_title),
        stringResource(R.string.services_hero_subtitle),
        modifier,
        hero = {
            // The busiest categories as quick picks, like Home's popular services.
            val top = (state as? UiState.Success)?.data.orEmpty().sortedByDescending { it.count }.take(6)
            if (top.isNotEmpty()) PillRow { top.forEach { c -> Pill(c.name) { onPick(c.name) } } }
        },
    ) {
        item { SectionLabel(stringResource(R.string.guides_title)) }
        items(guides, key = { "guide-" + it.id }) { g ->
            GuideRow(g) { onGuide(g.id) }
            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
        }
        when (val s = state) {
            UiState.Idle, UiState.Loading -> loadingRow(compact = true)
            is UiState.Failure -> errorRow(s.error, viewModel::refresh, compact = true)
            is UiState.Success -> {
                item {
                    SectionLabel(stringResource(R.string.services_title))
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
}

@Composable
private fun SectionLabel(text: String) = SectionHeader(text)

@Composable
private fun ServiceList(
    category: String,
    viewModel: QueryViewModel<String?, SearchResult>,
    modifier: Modifier,
) {
    val query by viewModel.query.collectAsStateWithLifecycle()
    val state by viewModel.results.collectAsStateWithLifecycle()
    val context = LocalContext.current
    HeroList(
        category,
        modifier = modifier,
        hero = {
            SearchField(query, viewModel::onQueryChange, stringResource(R.string.services_try), label = stringResource(R.string.services_filter_hint))
        },
    ) {
        queryResults(state, query, viewModel::retry, idlePrompt = null) { context.openUrl(it.url) }
    }
}
