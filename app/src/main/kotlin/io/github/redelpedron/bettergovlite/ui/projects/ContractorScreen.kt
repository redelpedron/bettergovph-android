package io.github.redelpedron.bettergovlite.ui.projects

import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Box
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.redelpedron.bettergovlite.R
import io.github.redelpedron.bettergovlite.data.Flood
import io.github.redelpedron.bettergovlite.data.SearchHitMapper
import io.github.redelpedron.bettergovlite.ui.common.Attribution
import io.github.redelpedron.bettergovlite.ui.common.DirItemBody
import io.github.redelpedron.bettergovlite.ui.common.ErrorBox
import io.github.redelpedron.bettergovlite.ui.common.HeroList
import io.github.redelpedron.bettergovlite.ui.common.SectionHeader
import io.github.redelpedron.bettergovlite.ui.common.HeroStat
import io.github.redelpedron.bettergovlite.ui.common.Pill
import io.github.redelpedron.bettergovlite.ui.common.PillRow
import io.github.redelpedron.bettergovlite.ui.common.LoadingBox
import io.github.redelpedron.bettergovlite.ui.common.UiState
import io.github.redelpedron.bettergovlite.ui.common.openUrl

private enum class Sort(val label: Int) { Cost(R.string.projects_sort_cost), Year(R.string.projects_sort_year), Name(R.string.projects_sort_name) }

@Composable
fun ContractorScreen(name: String, vm: ContractorViewModel, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    LaunchedEffect(name) { vm.open(name) }
    val shown by vm.state.collectAsStateWithLifecycle()
    // Until the view model switches over, it may still hold the last contractor.
    val state = shown.takeIf { it.name == name }?.state ?: UiState.Loading
    var sort by rememberSaveable { mutableIntStateOf(0) }

    val loaded = (state as? UiState.Success)?.data
    val total = remember(loaded) { loaded?.projects?.sumOf { it.cost ?: 0.0 } ?: 0.0 }
    val sorted = remember(loaded, sort) {
        val list = loaded?.projects.orEmpty()
        when (Sort.entries[sort]) {
            Sort.Cost -> list.sortedByDescending { it.cost ?: 0.0 }
            Sort.Year -> list.sortedByDescending { it.year.orEmpty() }
            Sort.Name -> list.sortedBy { it.description.lowercase() }
        }
    }
    HeroList(
        name,
        modifier = modifier,
        hero = {
            Pill("‹ " + stringResource(R.string.projects_tab_contractors), onClick = onBack)
            if (loaded != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HeroStat(loaded.projects.size.toString(), stringResource(R.string.projects_stat_projects), Modifier.weight(1f))
                    HeroStat(pesosShort(total), stringResource(R.string.projects_stat_cost), Modifier.weight(1f))
                }
                PillRow { Sort.entries.forEachIndexed { i, o -> Pill(stringResource(o.label), sort == i) { sort = i } } }
            }
        },
    ) {
        when (val s = state) {
            UiState.Idle, UiState.Loading -> item { LoadingBox(Modifier.height(160.dp)) }
            is UiState.Failure -> item { ErrorBox(s.error, vm::retry, Modifier.heightIn(min = 240.dp)) }
            is UiState.Success -> {
                s.data.profile?.takeIf { it.fields.isNotEmpty() || it.groups.isNotEmpty() }?.let { p ->
                    item { Column(Modifier.padding(16.dp)) { DirItemBody(p) } }
                }
                item(key = "__section__") { SectionHeader(stringResource(R.string.projects_stat_projects)) }
                items(sorted, key = { it.id }) { Box(Modifier.padding(horizontal = 12.dp, vertical = 4.dp)) { ProjectCard(it) } }
                item {
                    TextButton(
                        onClick = { context.openUrl(SearchHitMapper.SITE + "/flood-control-projects/contractors/" + Flood.slug(name)) },
                        Modifier.padding(horizontal = 4.dp),
                    ) { Text(stringResource(R.string.projects_open_site)) }
                    Attribution(stringResource(R.string.projects_source))
                }
            }
        }
    }
}
