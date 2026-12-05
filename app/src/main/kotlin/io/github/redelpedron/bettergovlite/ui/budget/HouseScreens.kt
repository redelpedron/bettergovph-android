package io.github.redelpedron.bettergovlite.ui.budget

import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.redelpedron.bettergovlite.R
import io.github.redelpedron.bettergovlite.data.Budget
import io.github.redelpedron.bettergovlite.ui.common.HeroBand
import io.github.redelpedron.bettergovlite.ui.common.HeroStat
import io.github.redelpedron.bettergovlite.ui.common.Hint
import io.github.redelpedron.bettergovlite.ui.common.LoaderViewModel
import io.github.redelpedron.bettergovlite.ui.common.PagedViewModel
import io.github.redelpedron.bettergovlite.ui.common.Pill
import io.github.redelpedron.bettergovlite.ui.common.PillRow
import io.github.redelpedron.bettergovlite.ui.common.SearchField
import io.github.redelpedron.bettergovlite.ui.common.SectionCard
import io.github.redelpedron.bettergovlite.ui.common.HeroPending
import io.github.redelpedron.bettergovlite.ui.common.UiState
import io.github.redelpedron.bettergovlite.ui.common.openUrl
import java.util.Locale
import io.github.redelpedron.bettergovlite.ui.theme.EdDown
import io.github.redelpedron.bettergovlite.ui.theme.EdUp
import io.github.redelpedron.bettergovlite.ui.common.LinkKind
import io.github.redelpedron.bettergovlite.ui.common.LinkText
import io.github.redelpedron.bettergovlite.ui.common.TextWithIcon

/** Behind the white "House only" tag, the same in both themes (white on it is 7:1). */
private val TagRed = Color(0xFFB3121F)

/** Filters of the House bill project list: comparison group and sort. */
data class HouseFilter(val group: String? = null, val sort: String = "house")

typealias HouseProjectsVm = PagedViewModel<HouseFilter, Budget.HgabProject, Budget.WithDisclaimers<Budget.HgabProjects>>
typealias HouseDistrictsVm = PagedViewModel<String, Budget.HgabDistrict, List<Budget.Disclaimer>>

/** The FY2027 House bill against the NEP: the four programs it lists project by project, and the districts. */
@Composable
fun HouseScreen(
    vm: LoaderViewModel<Budget.WithDisclaimers<Budget.HgabOverview>>,
    openProjects: (String) -> Unit,
    openDistricts: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    when (val s = vm.state.collectAsStateWithLifecycle().value) {
        UiState.Idle, UiState.Loading, is UiState.Failure -> HeroPending(s, vm::refresh, modifier, title = stringResource(R.string.house_title))
        is UiState.Success -> {
            val o = s.data.data
            LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                item(key = "hero") {
                    HeroBand(stringResource(R.string.house_title), o.summary.ifBlank { null }) {
                        PillRow {
                            o.datasets.forEach { d -> Pill(d.short ?: d.label) { openProjects(d.key) } }
                            Pill(stringResource(R.string.house_districts)) { openDistricts() }
                        }
                    }
                }
                item(key = "disclaimers") { Disclaimers(s.data.disclaimers) }
                o.datasets.forEach { d ->
                    item(key = "ds-" + d.key) {
                        SectionCard(d.label, seeAll = stringResource(R.string.house_projects), onSeeAll = { openProjects(d.key) }) {
                            d.agency?.let { Text(it, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                            Row(horizontalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.padding(vertical = 4.dp)) {
                                Figure(Budget.pesoShort(d.totals.nep), stringResource(R.string.house_nep))
                                Figure(Budget.pesoShort(d.house), d.houseStageLabel ?: stringResource(R.string.house_house))
                                d.bridge?.netPhp?.let { Figure((if (it < 0) "−" else "+") + Budget.pesoShort(kotlin.math.abs(it)), stringResource(R.string.house_net)) }
                            }
                            d.bridge?.ordered?.forEach { g ->
                                Row(
                                    Modifier.minimumInteractiveComponentSize().fillMaxWidth().clickable { openProjects(d.key + "|" + g.group) }.padding(vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(g.label, style = MaterialTheme.typography.bodyMedium, color = if (g.group == "house_only") EdDown else Color.Unspecified)
                                        g.sub?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(Budget.pesoShort(g.php), style = MaterialTheme.typography.labelLarge)
                                        Text("%,d rows".format(Locale.US, g.rows), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }
                item(key = "districts") {
                    SectionCard(stringResource(R.string.house_districts), seeAll = stringResource(R.string.house_open), onSeeAll = openDistricts) {
                        Text(stringResource(R.string.house_districts_blurb), style = MaterialTheme.typography.bodyMedium)
                    }
                }
                item(key = "credit") {
                    Column {
                        LinkText(
                            stringResource(R.string.house_methodology),
                            LinkKind.External,
                            onClick = { context.openUrl(Budget.SITE + "/hgab/2027/methodology") },
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                        Credit { context.openUrl(Budget.SITE + "/hgab/2027/overview") }
                    }
                }
            }
        }
    }
}

@Composable
private fun Figure(value: String, label: String) {
    Column {
        Text(value, style = MaterialTheme.typography.titleMedium)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
    }
}

/** The disclaimers the API sends with House bill data, shown as sent. */
@Composable
fun Disclaimers(list: List<Budget.Disclaimer>) {
    if (list.isEmpty()) return
    val context = LocalContext.current
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 12.dp)
            .background(io.github.redelpedron.bettergovlite.ui.theme.LocalEd.current.noticeBg, MaterialTheme.shapes.medium)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        list.forEach { d ->
            Text(d.title, style = MaterialTheme.typography.titleSmall)
            Text(d.body, style = MaterialTheme.typography.bodySmall)
            d.url?.let { u ->
                TextWithIcon(
                    stringResource(R.string.house_read_more),
                    LinkKind.External,
                    MaterialTheme.typography.labelMedium,
                    Modifier.minimumInteractiveComponentSize().clickable { context.openUrl(if (u.startsWith("/")) Budget.SITE + u else u) },
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
private fun rememberNearEnd(state: LazyListState, onEnd: () -> Unit, key: Any?) {
    val nearEnd by remember {
        derivedStateOf {
            val last = state.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            last >= state.layoutInfo.totalItemsCount - 3
        }
    }
    LaunchedEffect(nearEnd, key) { if (nearEnd) onEnd() }
}

private val groupShort = mapOf(
    "house_only" to "Added",
    "nep_only" to "Dropped",
    "increased" to "Raised",
    "decreased" to "Cut",
    "unchanged" to "Same",
    "scope_review" to "Scope review",
)

/** One program's comparison rows: filter by group, sort, search, and open the source pages. */
@Composable
fun HouseProjectsScreen(vm: HouseProjectsVm, title: String, modifier: Modifier = Modifier) {
    val query by vm.query.collectAsStateWithLifecycle()
    val filter by vm.filter.collectAsStateWithLifecycle()
    val s by vm.state.collectAsStateWithLifecycle()
    val list = rememberLazyListState()
    rememberNearEnd(list, vm::loadMore, s.next)
    LazyColumn(modifier.fillMaxSize(), state = list, contentPadding = PaddingValues(bottom = 12.dp)) {
        item(key = "hero") {
            HeroBand(title) {
                SearchField(query, vm::onQueryChange, stringResource(R.string.house_projects_hint))
                PillRow {
                    Pill(stringResource(R.string.budget_all), filter.group == null) { vm.onFilterChange(filter.copy(group = null)) }
                    Budget.HGAB_GROUPS.forEach { g -> Pill(groupShort[g] ?: g, filter.group == g) { vm.onFilterChange(filter.copy(group = g)) } }
                }
                PillRow {
                    listOf("house" to R.string.house_sort_house, "abs_delta" to R.string.house_sort_change, "nep" to R.string.house_sort_nep).forEach { (k, l) ->
                        Pill(stringResource(l), filter.sort == k) { vm.onFilterChange(filter.copy(sort = k)) }
                    }
                }
                s.total?.let {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HeroStat("%,d".format(Locale.US, it), stringResource(R.string.house_rows), Modifier.weight(1f))
                        s.extra?.data?.sums?.let { sums ->
                            HeroStat(Budget.pesoShort(sums.nep), stringResource(R.string.house_nep), Modifier.weight(1f))
                            HeroStat(Budget.pesoShort(sums.hgab3 ?: sums.hgab2), stringResource(R.string.house_house), Modifier.weight(1f))
                        }
                    }
                }
            }
        }
        item(key = "disclaimers") { Box(Modifier.padding(top = 10.dp)) { Disclaimers(s.extra?.disclaimers.orEmpty()) } }
        items(s.items, key = { it.id }) { p ->
            ProjectRow(p)
            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
        }
        item(key = "foot") { ListFoot(s.loading, s.error != null, s.items.isEmpty(), vm::retry) }
    }
}

@Composable
private fun ProjectRow(p: Budget.HgabProject) {
    val context = LocalContext.current
    var open by rememberSaveable(p.id) { mutableStateOf(false) }
    Column(
        Modifier.fillMaxWidth().clickable { open = !open }.padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            val label = (p.statusLabel ?: p.groupLabel ?: "").uppercase()
            if (label.isNotEmpty()) {
                Text(
                    label,
                    Modifier.background(if (p.group == "house_only") TagRed else MaterialTheme.colorScheme.surfaceContainerHigh)
                        .padding(horizontal = 4.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (p.group == "house_only") Color.White else MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold,
                )
            }
            if (p.held) Text(stringResource(R.string.budget_unconfirmed), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(p.title.orEmpty(), style = MaterialTheme.typography.bodyMedium, maxLines = if (open) Int.MAX_VALUE else 3, overflow = TextOverflow.Ellipsis)
        Text(
            buildString {
                append("NEP ").append(Budget.pesoShort(p.nep)).append(" → House ").append(Budget.pesoShort(p.house))
                p.delta?.let { append(" (").append(if (it < 0) "−" else "+").append(Budget.pesoShort(kotlin.math.abs(it))).append(")") }
            },
            style = MaterialTheme.typography.labelMedium,
            // As on the site: insertions in red, raised amounts green, cut amounts red.
            color = when {
                p.group == "house_only" -> EdDown
                (p.delta ?: 0.0) > 0 -> EdUp
                (p.delta ?: 0.0) < 0 -> EdDown
                else -> MaterialTheme.colorScheme.onSurface
            },
        )
        Text(
            listOfNotNull(p.pap ?: p.program, Budget.regionShort(p.region), p.office?.let(Budget::shortOffice)).joinToString(" · "),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = if (open) Int.MAX_VALUE else 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (open) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                p.pdf?.nep?.let { ExternalLink(stringResource(R.string.house_pdf_nep)) { context.openUrl(it) } }
                (p.pdf?.hgab3 ?: p.pdf?.hgab2)?.let { ExternalLink(stringResource(R.string.house_pdf_house)) { context.openUrl(it) } }
                ExternalLink(stringResource(R.string.house_record)) { context.openUrl(p.url) }
            }
        }
    }
}

@Composable
private fun ExternalLink(text: String, onClick: () -> Unit) {
    LinkText(text, LinkKind.External, onClick, style = MaterialTheme.typography.labelMedium)
}

@Composable
private fun ListFoot(loading: Boolean, failed: Boolean, empty: Boolean, retry: () -> Unit) {
    Box(Modifier.fillMaxWidth().padding(8.dp), contentAlignment = Alignment.Center) {
        when {
            loading -> CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
            failed -> TextButton(onClick = retry) { Text(stringResource(R.string.projects_more_failed)) }
            empty -> Hint(stringResource(R.string.budget_changes_none))
        }
    }
}

/** DPWH money by congressional district, through the district engineering offices that serve each. */
@Composable
fun HouseDistrictsScreen(vm: HouseDistrictsVm, modifier: Modifier = Modifier) {
    val query by vm.query.collectAsStateWithLifecycle()
    val sort by vm.filter.collectAsStateWithLifecycle()
    val s by vm.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val list = rememberLazyListState()
    rememberNearEnd(list, vm::loadMore, s.next)
    LazyColumn(modifier.fillMaxSize(), state = list, contentPadding = PaddingValues(bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item(key = "hero") {
            HeroBand(stringResource(R.string.house_districts), stringResource(R.string.house_districts_blurb)) {
                SearchField(query, vm::onQueryChange, stringResource(R.string.house_districts_hint))
                PillRow {
                    listOf("hgab3" to R.string.house_sort_house, "change" to R.string.house_sort_change, "gaa2026" to R.string.house_sort_gaa, "name" to R.string.house_sort_name)
                        .forEach { (k, l) -> Pill(stringResource(l), sort == k) { vm.onFilterChange(k) } }
                }
            }
        }
        item(key = "disclaimers") { Disclaimers(s.extra.orEmpty()) }
        items(s.items, key = { it.id }) { d -> DistrictCard(d) { d.url?.let { u -> context.openUrl(if (u.startsWith("/")) Budget.SITE + u else u) } } }
        item(key = "foot") { ListFoot(s.loading, s.error != null, s.items.isEmpty(), vm::retry) }
    }
}

@Composable
private fun DistrictCard(d: Budget.HgabDistrict, onClick: () -> Unit) {
    SectionCard(listOfNotNull(Budget.regionShort(d.region), d.attribution?.label).joinToString(" · "), Modifier.clickable(onClick = onClick)) {
        Text(d.label, style = MaterialTheme.typography.titleMedium)
        d.representative?.name?.let { Text("Rep. $it", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold) }
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.padding(vertical = 4.dp)) {
            Figure(Budget.pesoShort(d.headline.gaa2026), stringResource(R.string.house_gaa2026))
            Figure(Budget.pesoShort(d.headline.nep2027), stringResource(R.string.house_nep))
            Figure(Budget.pesoShort(d.headline.house2027), stringResource(R.string.house_house))
        }
        d.vsProposal.delta?.let {
            Text(
                stringResource(R.string.house_change_same_rows, (if (it < 0) "−" else "+") + Budget.pesoShort(kotlin.math.abs(it))),
                style = MaterialTheme.typography.labelMedium,
                color = if (it > 0) EdUp else if (it < 0) EdDown else MaterialTheme.colorScheme.onSurface,
            )
        }
        if (d.offices.isNotEmpty()) {
            Text(
                d.offices.joinToString(" · ") { "DPWH " + Budget.shortOffice(it.name) },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (d.headline.shared) d.headline.note?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
    }
}
