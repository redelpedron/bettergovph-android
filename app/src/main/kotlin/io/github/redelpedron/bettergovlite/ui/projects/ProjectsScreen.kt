package io.github.redelpedron.bettergovlite.ui.projects

import androidx.compose.material3.minimumInteractiveComponentSize
import io.github.redelpedron.bettergovlite.ui.theme.Eyebrow
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.redelpedron.bettergovlite.R
import io.github.redelpedron.bettergovlite.data.Flood
import io.github.redelpedron.bettergovlite.data.FloodProject
import io.github.redelpedron.bettergovlite.data.SearchHitMapper
import io.github.redelpedron.bettergovlite.ui.common.SectionHeader
import io.github.redelpedron.bettergovlite.ui.common.Attribution
import io.github.redelpedron.bettergovlite.ui.common.ErrorBox
import io.github.redelpedron.bettergovlite.ui.common.Hint
import io.github.redelpedron.bettergovlite.ui.common.LoadingBox
import io.github.redelpedron.bettergovlite.ui.common.HeroList
import io.github.redelpedron.bettergovlite.ui.common.Pill
import io.github.redelpedron.bettergovlite.ui.common.PillRow
import io.github.redelpedron.bettergovlite.ui.common.SearchField
import io.github.redelpedron.bettergovlite.ui.common.TypeFlag
import io.github.redelpedron.bettergovlite.ui.common.UiState
import io.github.redelpedron.bettergovlite.ui.common.openUrl
import java.text.NumberFormat
import java.util.Locale
import io.github.redelpedron.bettergovlite.ui.common.SubPageBack
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import io.github.redelpedron.bettergovlite.ui.common.LinkKind
import io.github.redelpedron.bettergovlite.ui.common.LinkText
import io.github.redelpedron.bettergovlite.ui.common.SectionCard
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.RadioButton
import androidx.compose.ui.semantics.Role
import io.github.redelpedron.bettergovlite.ui.common.ListCard
import io.github.redelpedron.bettergovlite.ui.common.loadingRow
import io.github.redelpedron.bettergovlite.ui.common.errorRow

private val whole: NumberFormat = NumberFormat.getNumberInstance(Locale.US).apply { maximumFractionDigits = 0 }

internal fun pesos(v: Double): String = "₱" + whole.format(v)

/** ₱547.6B style, for the big totals. */
internal fun pesosShort(v: Double): String = when {
    v >= 1e9 -> "₱%.1fB".format(Locale.US, v / 1e9)
    v >= 1e6 -> "₱%.1fM".format(Locale.US, v / 1e6)
    else -> pesos(v)
}

/** Flood control projects, as on bettergov.ph/flood-control-projects. */
@Composable
fun ProjectsScreen(vm: ProjectsViewModel, openContractor: (String) -> Unit, modifier: Modifier = Modifier) {
    var contractors by rememberSaveable { mutableStateOf(false) }
    // The band is drawn by the list below it, so the tabs, search and filters share one blue band.
    val tabs: @Composable () -> Unit = {
        PillRow {
            Pill(stringResource(R.string.projects_tab_projects), !contractors) { contractors = false }
            Pill(stringResource(R.string.projects_tab_contractors), contractors) { contractors = true }
        }
    }
    Column(modifier.fillMaxSize()) {
        if (contractors) ContractorList(vm.lookups.contractors, openContractor, tabs) else ProjectList(vm, openContractor, tabs)
    }
}

@Composable
private fun ProjectList(vm: ProjectsViewModel, openContractor: (String) -> Unit, tabs: @Composable () -> Unit) {
    val context = LocalContext.current
    val query by vm.query.collectAsStateWithLifecycle()
    val filters by vm.filters.collectAsStateWithLifecycle()
    val list by vm.list.collectAsStateWithLifecycle()
    val stats by vm.stats.collectAsStateWithLifecycle()
    var picking by remember { mutableStateOf<Flood.Field?>(null) }
    val listState = rememberLazyListState()
    val nearEnd by remember {
        derivedStateOf {
            val last = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            last >= listState.layoutInfo.totalItemsCount - 4
        }
    }
    LaunchedEffect(nearEnd, list) { if (nearEnd) vm.loadMore() }

    picking?.let { field ->
        OptionPicker(field, vm.lookups.options(field, filters), filters.values[field], onDismiss = { picking = null }) {
            vm.setFilter(field, it)
            picking = null
        }
    }

    HeroList(
        stringResource(R.string.projects_hero_title),
        stringResource(R.string.projects_hero_subtitle),
        state = listState,
        hero = {
            tabs()
            SearchField(query, vm::onQueryChange, stringResource(R.string.projects_try), label = stringResource(R.string.projects_hint))
            PillRow {
                Flood.Field.entries.forEach { f ->
                    val value = filters.values[f]
                    // A set filter keeps its name: "Year · 2024", not just "2024".
                    Pill(if (value != null) f.label + " · " + value else f.label, selected = value != null) { picking = f }
                }
                if (filters.active) Pill(stringResource(R.string.projects_clear), onClick = vm::clearFilters)
            }
        },
    ) {
        item(key = "stats") { Box(Modifier.padding(top = 12.dp, bottom = 8.dp)) { StatsCard(stats, vm::retry, openContractor) } }
        when (val s = list) {
            UiState.Idle, UiState.Loading -> loadingRow(compact = true)
            is UiState.Failure -> errorRow(s.error, vm::retry, compact = true)
            is UiState.Success -> {
                if (s.data.items.isEmpty()) {
                    item { Hint(stringResource(R.string.projects_none)) }
                } else {
                    // Search counts stop at 1,000; when the totals know more, say both.
                    val all = (stats as? UiState.Success)?.data?.totalProjects
                    item(key = "__count__") {
                        val count = if (all != null && all > s.data.total) {
                            stringResource(R.string.projects_count_of, whole.format(s.data.total), whole.format(all))
                        } else {
                            stringResource(R.string.projects_count, whole.format(s.data.total))
                        }
                        SectionHeader(count)
                    }
                    items(s.data.items, key = { it.id }) { Inset { ProjectCard(it, openContractor) } }
                    if (s.data.loadingMore) {
                        item {
                            Box(Modifier.fillMaxWidth().padding(8.dp), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
                            }
                        }
                    } else if (s.data.pageFailed) {
                        item {
                            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                TextButton(onClick = { vm.loadMore(retry = true) }) { Text(stringResource(R.string.projects_more_failed)) }
                            }
                        }
                    }
                }
            }
        }
        item {
            TextButton(onClick = { context.openUrl(SearchHitMapper.SITE + "/flood-control-projects") }, Modifier.padding(horizontal = 4.dp)) {
                Text(stringResource(R.string.projects_open_site))
            }
            Attribution(stringResource(R.string.projects_source))
        }
    }
}

@Composable
private fun StatsCard(state: UiState<Flood.Stats>, retry: () -> Unit, openContractor: (String) -> Unit) {
    var charts by rememberSaveable { mutableStateOf(false) }
    SectionCard(stringResource(R.string.projects_totals)) {
        when (state) {
            UiState.Idle, UiState.Loading -> Box(Modifier.fillMaxWidth().height(64.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
            }
            is UiState.Failure -> TextButton(onClick = retry, Modifier.padding(4.dp)) {
                Text(stringResource(R.string.projects_stats_failed))
            }
            is UiState.Success -> {
                val st = state.data
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth()) {
                        Stat(whole.format(st.totalProjects), stringResource(R.string.projects_stat_projects), Modifier.weight(1f))
                        Stat(pesosShort(st.totalCost), stringResource(R.string.projects_stat_cost), Modifier.weight(1f))
                        Stat(whole.format(st.uniqueContractors), stringResource(R.string.projects_stat_contractors), Modifier.weight(1f))
                    }
                    if (st.partial) {
                        Text(
                            stringResource(R.string.projects_stats_partial, whole.format(st.counted)),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    LinkText(
                        stringResource(if (charts) R.string.projects_hide_charts else R.string.projects_show_charts),
                        if (charts) LinkKind.Collapse else LinkKind.Expand,
                        onClick = { charts = !charts },
                    )
                    if (charts) {
                        Bars(stringResource(R.string.projects_by_year), st.byYear)
                        Bars(stringResource(R.string.projects_by_region), st.byRegion)
                        Bars(stringResource(R.string.projects_by_type), st.byType)
                        Bars(stringResource(R.string.projects_top_contractors), st.topContractors, openContractor)
                    }
                }
            }
        }
    }
}

@Composable
private fun Stat(value: String, label: String, modifier: Modifier) {
    Column(modifier) {
        Text(value, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
    }
}

/** A simple horizontal bar list: label, bar scaled to the largest count, count. */
@Composable
private fun Bars(title: String, data: List<Flood.Count>, onClick: ((String) -> Unit)? = null) {
    if (data.isEmpty()) return
    val max = data.maxOf { it.count }.coerceAtLeast(1)
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(title.uppercase(), style = Eyebrow, color = MaterialTheme.colorScheme.onPrimaryContainer)
        data.forEach { c ->
            Row(
                Modifier.minimumInteractiveComponentSize().fillMaxWidth().then(if (onClick != null) Modifier.clickable { onClick(c.value) } else Modifier),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(c.value, Modifier.width(132.dp), style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Box(Modifier.weight(1f).padding(horizontal = 6.dp)) {
                    Box(
                        Modifier.fillMaxWidth(c.count / max.toFloat()).height(8.dp)
                            .background(MaterialTheme.colorScheme.primary, MaterialTheme.shapes.extraSmall),
                    )
                }
                Text(whole.format(c.count), style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
private fun OptionPicker(
    field: Flood.Field,
    options: List<Flood.Count>,
    selected: String?,
    onDismiss: () -> Unit,
    onPick: (String?) -> Unit,
) {
    var filter by remember { mutableStateOf("") }
    val shown = remember(filter, options) { options.filter { it.value.contains(filter.trim(), ignoreCase = true) } }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(field.label) },
        text = {
            Column {
                if (options.size > 12) SearchField(filter, { filter = it }, stringResource(R.string.projects_filter_hint))
                LazyColumn(Modifier.heightIn(max = 360.dp)) {
                    item { Option(stringResource(R.string.projects_any), null, selected == null) { onPick(null) } }
                    items(shown, key = { it.value }) { o -> Option(o.value, o.count, o.value == selected) { onPick(o.value) } }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.close)) } },
    )
}

@Composable
private fun Option(label: String, count: Int?, selected: Boolean, onClick: () -> Unit) {
    // A radio button and a selectable row, so the choice isn't shown by color alone.
    Row(
        Modifier.fillMaxWidth().selectable(selected = selected, role = Role.RadioButton, onClick = onClick).padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null, Modifier.minimumInteractiveComponentSize())
        Text(
            label,
            Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
        )
        count?.let { Text(whole.format(it), style = MaterialTheme.typography.labelSmall) }
    }
    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
}

@Composable
private fun ContractorList(all: List<Flood.Count>, openContractor: (String) -> Unit, tabs: @Composable () -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    val sorted = remember(all) { all.sortedByDescending { it.count } }
    val shown = remember(query, sorted) { sorted.filter { it.value.contains(query.trim(), ignoreCase = true) } }
    HeroList(
        stringResource(R.string.projects_hero_title),
        stringResource(R.string.projects_hero_subtitle),
        hero = {
            tabs()
            SearchField(query, { query = it }, stringResource(R.string.projects_contractor_hint))
        },
    ) {
        item { SectionHeader(stringResource(R.string.projects_contractor_count, whole.format(shown.size))) }
        items(shown, key = { it.value }) { c ->
            Row(
                Modifier.fillMaxWidth().clickable { openContractor(c.value) }.padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(c.value, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(
                    pluralStringResource(R.plurals.projects_n_projects, c.count, c.count),
                    Modifier.padding(start = 8.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
        }
        item { Attribution(stringResource(R.string.projects_source)) }
    }
}

@Composable
internal fun ProjectCard(p: FloodProject, openContractor: ((String) -> Unit)? = null) {
    ListCard {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            listOfNotNull(p.typeOfWork, p.year).joinToString(" · ").takeIf { it.isNotEmpty() }?.let { TypeFlag(it) }
            Text(p.description, style = MaterialTheme.typography.titleSmall)
            p.location?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            p.contractor?.let { name ->
                Text(
                    stringResource(R.string.projects_contractor, name),
                    Modifier.then(
                        if (openContractor != null) Modifier.minimumInteractiveComponentSize().clickable(role = Role.Button) { openContractor(name) } else Modifier,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (openContractor != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                )
            }
            p.cost?.let {
                Text(pesos(it), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

/**
 * The Projects tab: the lists, or one contractor over them. Back from a
 * contractor returns to the list where it was left, scroll and all.
 */
@Composable
fun ProjectsTab(vm: ProjectsViewModel, contractorVm: ContractorViewModel, modifier: Modifier = Modifier) {
    var contractor by rememberSaveable { mutableStateOf<String?>(null) }
    val open = contractor
    val pages = rememberSaveableStateHolder()
    if (open != null) {
        SubPageBack { contractor = null }
        pages.SaveableStateProvider("contractor-$open") { ContractorScreen(open, contractorVm, modifier) }
    } else {
        pages.SaveableStateProvider("lists") { ProjectsScreen(vm, { contractor = it }, modifier) }
    }
}

/** Cards below the band sit 12dp in from the edges, like Home's sections. */
@Composable
private fun Inset(content: @Composable () -> Unit) {
    Box(Modifier.padding(horizontal = 12.dp, vertical = 4.dp)) { content() }
}
