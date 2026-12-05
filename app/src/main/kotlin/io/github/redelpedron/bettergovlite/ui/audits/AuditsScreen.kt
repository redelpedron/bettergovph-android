package io.github.redelpedron.bettergovlite.ui.audits

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.redelpedron.bettergovlite.R
import io.github.redelpedron.bettergovlite.data.Audits
import io.github.redelpedron.bettergovlite.data.BetterGovApi
import io.github.redelpedron.bettergovlite.data.Special
import io.github.redelpedron.bettergovlite.data.apiCall
import io.github.redelpedron.bettergovlite.ui.budget.Bar
import io.github.redelpedron.bettergovlite.ui.common.FreshnessNote
import io.github.redelpedron.bettergovlite.ui.common.HeroBand
import io.github.redelpedron.bettergovlite.ui.common.HeroPending
import io.github.redelpedron.bettergovlite.ui.common.HeroStat
import io.github.redelpedron.bettergovlite.ui.common.Hint
import io.github.redelpedron.bettergovlite.ui.common.LinkKind
import io.github.redelpedron.bettergovlite.ui.common.LinkText
import io.github.redelpedron.bettergovlite.ui.common.LoaderViewModel
import io.github.redelpedron.bettergovlite.ui.common.Page
import io.github.redelpedron.bettergovlite.ui.common.PagedViewModel
import io.github.redelpedron.bettergovlite.ui.common.Pill
import io.github.redelpedron.bettergovlite.ui.common.PillRow
import io.github.redelpedron.bettergovlite.ui.common.SearchField
import io.github.redelpedron.bettergovlite.ui.common.SectionCard
import io.github.redelpedron.bettergovlite.ui.common.SectionHeader
import io.github.redelpedron.bettergovlite.ui.common.SubPageBack
import io.github.redelpedron.bettergovlite.ui.common.UiState
import io.github.redelpedron.bettergovlite.ui.common.errorRow
import io.github.redelpedron.bettergovlite.ui.common.loadingRow
import io.github.redelpedron.bettergovlite.ui.common.openUrl
import io.github.redelpedron.bettergovlite.ui.common.toUiState
import io.github.redelpedron.bettergovlite.ui.theme.EdDown
import io.github.redelpedron.bettergovlite.ui.theme.EdUp
import io.github.redelpedron.bettergovlite.ui.theme.EdWarn
import io.github.redelpedron.bettergovlite.ui.theme.Eyebrow
import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/*
 * Public audits (audits.bettergov.ph): what the Commission on Audit said
 * about each local government's and national department's books. Each part
 * (the nationwide figures, the search, the departments, one file) loads and
 * fails on its own, and opened files are kept for offline reading.
 */

typealias LguSearchVm = PagedViewModel<String?, Audits.Lgu, Unit>

/** The hub's nationwide figures and department list, each loaded and kept on its own. */
class AuditsViewModel(private val api: BetterGovApi) : ViewModel() {

    private val _overview = MutableStateFlow<UiState<Special.Snapshot<Audits.Overview>>>(UiState.Loading)
    val overview: StateFlow<UiState<Special.Snapshot<Audits.Overview>>> = _overview.asStateFlow()

    private val _departments = MutableStateFlow<UiState<Special.Snapshot<List<Audits.Department>>>>(UiState.Idle)
    val departments: StateFlow<UiState<Special.Snapshot<List<Audits.Department>>>> = _departments.asStateFlow()

    init {
        loadOverview()
    }

    fun loadOverview() {
        _overview.value = UiState.Loading
        viewModelScope.launch { _overview.value = apiCall { api.auditsOverview() }.toUiState() }
    }

    /** Loads the departments the first time National is picked, and again on retry. */
    fun loadDepartments(force: Boolean = false) {
        if (!force && (_departments.value is UiState.Success || _departments.value == UiState.Loading)) return
        _departments.value = UiState.Loading
        viewModelScope.launch { _departments.value = apiCall { api.auditsDepartments() }.toUiState() }
    }
}

/** One local government's file; a picked year loads that year's statement. */
class LguViewModel(private val api: BetterGovApi, private val slug: String) : ViewModel() {

    private val _year = MutableStateFlow<Int?>(null)
    val year: StateFlow<Int?> = _year.asStateFlow()

    private val _file = MutableStateFlow<UiState<Special.Snapshot<Audits.LguDossier>>>(UiState.Loading)
    val file: StateFlow<UiState<Special.Snapshot<Audits.LguDossier>>> = _file.asStateFlow()

    private var job: kotlinx.coroutines.Job? = null

    init {
        load()
    }

    fun selectYear(y: Int) {
        if ((_file.value as? UiState.Success)?.data?.value?.year == y) return
        _year.value = y
        load()
    }

    fun load() {
        job?.cancel()
        _file.value = UiState.Loading
        val y = _year.value
        job = viewModelScope.launch { _file.value = apiCall { api.auditsLgu(slug, y) }.toUiState() }
    }
}

private enum class Scope { Local, National }

/** The hub, and the local government or department opened from it. */
@Composable
fun AuditsScreen(vm: AuditsViewModel, api: BetterGovApi, modifier: Modifier = Modifier) {
    var lgu by rememberSaveable { mutableStateOf<String?>(null) }
    var department by rememberSaveable { mutableStateOf<String?>(null) }
    SubPageBack(enabled = lgu != null || department != null) {
        lgu = null
        department = null
    }
    val search = viewModel(key = "audits-lgus") {
        LguSearchVm(null) { q, type, offset ->
            val page = api.auditsLgus(q, type, offset)
            val next = offset + page.items.size
            Page(page.items, page.total.toLong(), next.takeIf { page.items.isNotEmpty() && it < page.total }, Unit)
        }
    }
    val pages = rememberSaveableStateHolder()
    pages.SaveableStateProvider(listOfNotNull("hub", lgu, department).joinToString("/")) {
        val l = lgu
        val d = department
        when {
            l != null -> LguScreen(viewModel(key = "audits-lgu-$l") { LguViewModel(api, l) }, l, modifier)
            d != null -> DepartmentScreen(
                viewModel(key = "audits-dept-$d") { LoaderViewModel { api.auditsDepartment(d) } },
                d,
                modifier,
            )
            else -> Hub(vm, search, modifier, openLgu = { lgu = it }, openDepartment = { department = it })
        }
    }
}

@Composable
private fun Hub(
    vm: AuditsViewModel,
    search: LguSearchVm,
    modifier: Modifier,
    openLgu: (String) -> Unit,
    openDepartment: (String) -> Unit,
) {
    var scope by rememberSaveable { mutableStateOf(Scope.Local) }
    var deptQuery by rememberSaveable { mutableStateOf("") }
    val overview by vm.overview.collectAsStateWithLifecycle()
    val departments by vm.departments.collectAsStateWithLifecycle()
    val query by search.query.collectAsStateWithLifecycle()
    val type by search.filter.collectAsStateWithLifecycle()
    val results by search.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val list = rememberLazyListState()
    val nearEnd by remember {
        derivedStateOf {
            val last = list.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            last >= list.layoutInfo.totalItemsCount - 3
        }
    }
    LaunchedEffect(nearEnd, results.next, scope) { if (nearEnd && scope == Scope.Local) search.loadMore() }
    LaunchedEffect(scope) { if (scope == Scope.National) vm.loadDepartments() }
    val ov = (overview as? UiState.Success)?.data

    LazyColumn(modifier.fillMaxSize(), state = list, contentPadding = PaddingValues(bottom = 12.dp)) {
        item(key = "hero") {
            HeroBand(subtitle = stringResource(R.string.audits_subtitle)) {
                PillRow {
                    Pill(stringResource(R.string.audits_local), scope == Scope.Local) { scope = Scope.Local }
                    Pill(stringResource(R.string.audits_national), scope == Scope.National) { scope = Scope.National }
                }
                if (scope == Scope.Local) {
                    SearchField(
                        query,
                        search::onQueryChange,
                        stringResource(R.string.audits_local_try),
                        label = stringResource(R.string.audits_local_hint),
                    )
                    PillRow {
                        Pill(stringResource(R.string.audits_type_all), type == null) { search.onFilterChange(null) }
                        Audits.LGU_TYPES.forEach { t -> Pill(typeName(t), type == t) { search.onFilterChange(t) } }
                    }
                    val o = ov?.value
                    if (o != null) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            HeroStat(count(o.entityCount), stringResource(R.string.audits_stat_lgus), Modifier.weight(1f))
                            o.opinions?.let { c ->
                                val clean = c.byOpinion["Unmodified"] ?: 0
                                if (c.total > 0) {
                                    HeroStat(percent(clean, c.total), stringResource(R.string.audits_stat_clean, c.year), Modifier.weight(1f))
                                }
                            }
                            o.totalFindings?.let { HeroStat(count(it), stringResource(R.string.audits_stat_findings), Modifier.weight(1f)) }
                        }
                    }
                } else {
                    SearchField(
                        deptQuery,
                        { deptQuery = it },
                        stringResource(R.string.audits_national_try),
                        label = stringResource(R.string.audits_national_hint),
                    )
                }
            }
        }
        if (scope == Scope.Local) {
            localPart(ov, overview, vm, search, query, results, openLgu)
        } else {
            nationalPart(departments, deptQuery, vm, openDepartment)
        }
        item(key = "credit") { AuditsCredit { context.openUrl(Audits.SITE + if (scope == Scope.National) "/nga" else "/local") } }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.localPart(
    ov: Special.Snapshot<Audits.Overview>?,
    overview: UiState<Special.Snapshot<Audits.Overview>>,
    vm: AuditsViewModel,
    search: LguSearchVm,
    query: String,
    results: PagedViewModel.State<Audits.Lgu, Unit>,
    openLgu: (String) -> Unit,
) {
    val searching = query.isNotBlank()
    if (!searching) {
        val counts = ov?.value?.opinions
        if (counts != null) {
            item(key = "opinions") {
                SectionCard(stringResource(R.string.audits_opinions_year, counts.year)) {
                    OpinionCounts(counts.byOpinion, counts.total)
                    Hint(stringResource(R.string.audits_opinions_note), Modifier.padding(top = 4.dp))
                }
            }
            item(key = "fresh") { FreshnessNote(ov.status, ov.fetchedAt) }
        } else if (overview is UiState.Failure) {
            // The nationwide figures fail alone; the list below still works.
            errorRow(overview.error, vm::loadOverview, key = "overview-error", compact = true)
        }
    }
    item(key = "list-head") {
        val total = results.total
        SectionHeader(
            when {
                total == null -> stringResource(R.string.audits_lgus)
                searching -> stringResource(R.string.audits_matches, count(total.toInt()))
                else -> stringResource(R.string.audits_lgus_largest, count(total.toInt()))
            },
        )
    }
    items(results.items, key = { "lgu-" + it.slug }) { l -> LguRow(l) { openLgu(l.slug) } }
    item(key = "list-foot") {
        Box(Modifier.fillMaxWidth().padding(8.dp), contentAlignment = Alignment.Center) {
            when {
                results.loading -> CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
                results.error != null && results.items.isEmpty() -> io.github.redelpedron.bettergovlite.ui.common.ErrorBox(results.error, search::retry)
                results.error != null -> TextButton(onClick = search::retry) { Text(stringResource(R.string.audits_more_failed)) }
                results.items.isEmpty() -> Hint(stringResource(R.string.search_no_results, query.trim()))
            }
        }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.nationalPart(
    departments: UiState<Special.Snapshot<List<Audits.Department>>>,
    query: String,
    vm: AuditsViewModel,
    openDepartment: (String) -> Unit,
) {
    when (departments) {
        UiState.Idle, UiState.Loading -> loadingRow(key = "dept-loading", compact = true)
        is UiState.Failure -> errorRow(departments.error, { vm.loadDepartments(force = true) }, key = "dept-error")
        is UiState.Success -> {
            val q = query.trim().lowercase(Locale.ROOT)
            val all = departments.data.value
            val shown = all.filter { q.isEmpty() || it.name.lowercase(Locale.ROOT).contains(q) || it.code?.lowercase(Locale.ROOT)?.contains(q) == true }
            val (active, former) = shown.partition { it.isActive }
            item(key = "dept-head") { SectionHeader(stringResource(R.string.audits_departments, active.size)) }
            items(active, key = { "dept-" + it.slug }) { d -> DepartmentRow(d) { openDepartment(d.slug) } }
            if (former.isNotEmpty()) {
                item(key = "dept-former-head") { SectionHeader(stringResource(R.string.audits_departments_former, former.size)) }
                items(former, key = { "dept-" + it.slug }) { d -> DepartmentRow(d) { openDepartment(d.slug) } }
            }
            if (shown.isEmpty()) item(key = "dept-none") { Hint(stringResource(R.string.search_no_results, query.trim())) }
            item(key = "dept-fresh") { FreshnessNote(departments.data.status, departments.data.fetchedAt) }
        }
    }
}

@Composable
private fun LguRow(l: Audits.Lgu, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(l.name, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(
                listOf(typeName(l.type), Audits.place(l.province, l.region)).filter { it.isNotBlank() }.joinToString(" · "),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Column(Modifier.padding(start = 8.dp), horizontalAlignment = Alignment.End) {
            l.latestOpinion?.let { OpinionLabel(it) }
            if (l.latestAssets != null) {
                Text(
                    stringResource(R.string.audits_assets_short, Audits.peso(l.latestAssets)),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
}

@Composable
private fun DepartmentRow(d: Audits.Department, onClick: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(d.name, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
        val parts = listOfNotNull(
            d.code,
            d.latestYear?.let { "CY $it" },
            opinionSummary(d.latestOpinions),
            if (d.latestFindingsCount > 0) stringResource(R.string.audits_findings_count, d.latestFindingsCount) else null,
        )
        Text(parts.joinToString(" · "), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
}

/** A local government's file: the year's opinion, statement and findings, and every year at a glance. */
@Composable
private fun LguScreen(vm: LguViewModel, slug: String, modifier: Modifier) {
    val context = LocalContext.current
    when (val s = vm.file.collectAsStateWithLifecycle().value) {
        UiState.Idle, UiState.Loading, is UiState.Failure -> HeroPending(s, vm::load, modifier, subtitle = stringResource(R.string.audits_lgu_subtitle))
        is UiState.Success -> {
            val f = s.data.value
            val p = f.profile
            LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 12.dp)) {
                item(key = "hero") {
                    HeroBand(
                        p.name,
                        listOfNotNull(
                            typeName(p.type),
                            Audits.place(p.province, p.region).ifEmpty { null },
                            p.incomeClass?.let { stringResource(R.string.audits_income_class, it.trimEnd('*')) },
                        ).joinToString(" · "),
                    ) {
                        PillRow { f.years.sortedDescending().forEach { y -> Pill(y.toString(), y == f.year) { vm.selectYear(y) } } }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            HeroStat(Audits.peso(f.assets), stringResource(R.string.audits_assets), Modifier.weight(1f))
                            HeroStat(Audits.peso(f.revenue), stringResource(R.string.audits_revenue), Modifier.weight(1f))
                            HeroStat(Audits.peso(f.surplus), stringResource(R.string.audits_surplus), Modifier.weight(1f))
                        }
                    }
                }
                item(key = "fresh") { FreshnessNote(s.data.status, s.data.fetchedAt) }
                val op = f.opinion
                item(key = "opinion") {
                    SectionCard(stringResource(R.string.audits_opinion_year, f.year)) {
                        if (op == null) {
                            Hint(stringResource(R.string.audits_no_opinion))
                        } else {
                            OpinionBlock(op.opinion, op.rawOpinion)
                            op.sourceFile?.let { file ->
                                LinkText(
                                    stringResource(R.string.audits_source_page, file, op.sourcePage ?: 1),
                                    LinkKind.External,
                                    { context.openUrl(Audits.lguPdf(file, op.sourcePage)) },
                                )
                            }
                        }
                    }
                }
                item(key = "statement") {
                    SectionCard(stringResource(R.string.audits_statement_year, f.year)) {
                        if (!f.submitted) Hint(stringResource(R.string.audits_not_submitted))
                        Figure(stringResource(R.string.audits_assets), Audits.peso(f.assets), Audits.change(f.assetsChange))
                        Figure(stringResource(R.string.audits_liabilities), Audits.peso(f.liabilities))
                        Figure(stringResource(R.string.audits_equity), Audits.peso(f.equity))
                        Figure(stringResource(R.string.audits_revenue), Audits.peso(f.revenue), Audits.change(f.revenueChange))
                        Figure(stringResource(R.string.audits_expenses), Audits.peso(f.expenses))
                        Figure(stringResource(R.string.audits_surplus), Audits.peso(f.surplus))
                        Figure(stringResource(R.string.audits_cash_end), Audits.peso(f.cashEnd))
                        f.debtToAssets?.let { Figure(stringResource(R.string.audits_debt_ratio), String.format(Locale.US, "%.1f%%", it)) }
                        if (f.revenuePerCapita != null && f.population != null) {
                            Figure(
                                stringResource(R.string.audits_revenue_per_person),
                                Audits.peso(f.revenuePerCapita),
                                stringResource(R.string.audits_population, count(f.population.toInt())),
                            )
                        }
                        val notes = listOfNotNull(f.standard?.let { stringResource(R.string.audits_standard, it) }, f.sourceFile?.let { "$it, p. ${f.sourcePage ?: 1}" })
                        if (notes.isNotEmpty()) Hint(notes.joinToString(" · "), Modifier.padding(top = 4.dp))
                    }
                }
                val findings = op?.findings.orEmpty()
                if (findings.isNotEmpty()) {
                    item(key = "findings-head") { SectionHeader(stringResource(R.string.audits_findings_year, f.year, findings.size)) }
                    items(findings.size, key = { "finding-$it" }) { i ->
                        val x = findings[i]
                        FindingRow(x.category, x.text, x.amount, x.page, pdf = op?.sourceFile?.let { Audits.lguPdf(it, x.page) })
                    }
                }
                val trend = f.timeline.filter { it.assets != null }
                if (trend.size > 1) {
                    item(key = "trend") {
                        SectionCard(stringResource(R.string.audits_assets_trend)) {
                            val max = trend.maxOf { it.assets ?: 0.0 }.coerceAtLeast(1.0)
                            trend.sortedByDescending { it.fy }.forEach { t ->
                                Bar("CY ${t.fy}", Audits.peso(t.assets), ((t.assets ?: 0.0) / max).toFloat(), highlight = t.fy == f.year) { vm.selectYear(t.fy) }
                            }
                        }
                    }
                }
                if (f.opinions.isNotEmpty()) {
                    item(key = "history") {
                        SectionCard(stringResource(R.string.audits_opinion_history)) {
                            f.opinions.sortedByDescending { it.fy }.forEach { o ->
                                Row(
                                    Modifier.fillMaxWidth().heightIn(min = 44.dp).clickable { vm.selectYear(o.fy) }.padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        "CY ${o.fy}",
                                        Modifier.weight(1f),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (o.fy == f.year) FontWeight.Bold else FontWeight.Normal,
                                    )
                                    if (o.findings.isNotEmpty()) {
                                        Text(
                                            stringResource(R.string.audits_findings_count, o.findings.size),
                                            Modifier.padding(end = 10.dp),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    OpinionLabel(o.opinion)
                                }
                            }
                        }
                    }
                }
                item(key = "credit") { AuditsCredit { context.openUrl(Audits.lguPage(slug, f.year)) } }
            }
        }
    }
}

/** A national department: one year's totals, each agency's opinion, and COA's findings. */
@Composable
private fun DepartmentScreen(vm: LoaderViewModel<Special.Snapshot<Audits.DepartmentFile>>, slug: String, modifier: Modifier) {
    val context = LocalContext.current
    var picked by rememberSaveable { mutableStateOf<Int?>(null) }
    when (val s = vm.state.collectAsStateWithLifecycle().value) {
        UiState.Idle, UiState.Loading, is UiState.Failure -> HeroPending(s, vm::refresh, modifier, subtitle = stringResource(R.string.audits_dept_subtitle))
        is UiState.Success -> {
            val d = s.data.value
            val year = picked ?: d.years.firstOrNull() ?: 0
            val y = d.year(year)
            LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 12.dp)) {
                item(key = "hero") {
                    HeroBand(
                        d.meta.name,
                        listOfNotNull(d.meta.code, y?.agencyCount?.takeIf { it > 0 }?.let { stringResource(R.string.audits_agencies, it) }).joinToString(" · ").ifEmpty { null },
                    ) {
                        PillRow { d.years.forEach { yr -> Pill(yr.toString(), yr == year) { picked = yr } } }
                        if (y != null) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                HeroStat(Audits.peso(y.assets), stringResource(R.string.audits_assets), Modifier.weight(1f))
                                HeroStat(Audits.peso(y.allotments), stringResource(R.string.audits_allotments), Modifier.weight(1f))
                                HeroStat(Audits.peso(y.disallowances), stringResource(R.string.audits_disallowances), Modifier.weight(1f))
                            }
                        }
                    }
                }
                item(key = "fresh") { FreshnessNote(s.data.status, s.data.fetchedAt) }
                if (y != null) {
                    item(key = "figures-$year") {
                        SectionCard(stringResource(R.string.audits_statement_year, year)) {
                            Figure(stringResource(R.string.audits_assets), Audits.peso(y.assets))
                            Figure(stringResource(R.string.audits_liabilities), Audits.peso(y.liabilities))
                            Figure(stringResource(R.string.audits_net_assets), Audits.peso(y.netAssets))
                            Figure(stringResource(R.string.audits_revenue), Audits.peso(y.revenue))
                            Figure(stringResource(R.string.audits_expenses), Audits.peso(y.expenses))
                            Figure(stringResource(R.string.audits_surplus), Audits.peso(y.surplusDeficit))
                            Figure(stringResource(R.string.audits_allotments), Audits.peso(y.allotments))
                            Figure(stringResource(R.string.audits_obligations), Audits.peso(y.obligations), y.obligationRatePct?.let { rate(it) })
                            Figure(stringResource(R.string.audits_disbursements), Audits.peso(y.disbursements), y.disbursementRatePct?.let { rate(it) })
                            Figure(stringResource(R.string.audits_disallowances), Audits.peso(y.disallowances))
                        }
                    }
                }
                val opinions = d.opinions(year)
                if (opinions.isNotEmpty()) {
                    item(key = "opinions-head-$year") { SectionHeader(stringResource(R.string.audits_agency_opinions, year)) }
                    items(opinions.size, key = { "op-$year-$it" }) { i ->
                        val o = opinions[i]
                        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(o.agencyName, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                                OpinionLabel(o.opinion)
                            }
                            o.reasonsText?.takeIf { it.isNotBlank() }?.let {
                                Text(it.trim().removePrefix("- "), style = MaterialTheme.typography.bodySmall, maxLines = 8, overflow = TextOverflow.Ellipsis)
                            }
                            o.sourcePage?.let { Text("p. $it", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                        }
                        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                    }
                } else if (y != null && y.opinions.values.sum() > 0) {
                    item(key = "opinions-sum-$year") {
                        SectionCard(stringResource(R.string.audits_agency_opinions, year)) { OpinionCounts(y.opinions, y.opinions.values.sum()) }
                    }
                }
                val findings = d.findings(year)
                if (findings.isNotEmpty()) {
                    item(key = "findings-head-$year") { SectionHeader(stringResource(R.string.audits_findings_year, year, findings.size)) }
                    items(findings.size, key = { "dfinding-$year-$it" }) { i ->
                        val x = findings[i]
                        // The observation is this agency's own line, often cut short in the
                        // report's table; the category title is COA's government-wide finding.
                        val own = x.observation?.trim()?.takeIf { it.isNotEmpty() }
                        FindingRow(
                            listOfNotNull(x.agencyName, x.projectOrFund).joinToString(" · ").ifEmpty { null },
                            own ?: x.categoryTitle.orEmpty(),
                            x.amount,
                            x.sourcePage,
                            recommendation = x.recommendation,
                            context = if (own != null) x.categoryTitle else null,
                            cut = own != null && own.last() !in ".!?)",
                        )
                    }
                }
                if (d.history.size > 1) {
                    item(key = "trend") {
                        SectionCard(stringResource(R.string.audits_assets_trend)) {
                            val rows = d.history.filter { it.assets != null }.sortedByDescending { it.year }
                            val max = rows.maxOfOrNull { it.assets ?: 0.0 }?.coerceAtLeast(1.0) ?: 1.0
                            rows.forEach { h -> Bar("CY ${h.year}", Audits.peso(h.assets), ((h.assets ?: 0.0) / max).toFloat(), highlight = h.year == year) { picked = h.year } }
                        }
                    }
                }
                item(key = "credit") { AuditsCredit { context.openUrl(Audits.ngaPage(slug, year)) } }
            }
        }
    }
}

/** Counts of each opinion as bars, best first; kinds with none are left out. */
@Composable
private fun OpinionCounts(byOpinion: Map<String, Int>, total: Int) {
    val max = byOpinion.values.maxOrNull()?.coerceAtLeast(1) ?: 1
    Audits.OPINIONS.forEach { o ->
        val n = byOpinion[o] ?: 0
        if (n > 0) Bar(opinionName(o), count(n) + " · " + percent(n, total), n.toFloat() / max)
    }
}

/** The opinion in its color, with what it means in plain words, and COA's own wording when it differs. */
@Composable
private fun OpinionBlock(opinion: String, raw: String?) {
    Column(Modifier.semantics(mergeDescendants = true) {}, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(opinionName(opinion), style = MaterialTheme.typography.titleMedium, color = toneColor(opinion), fontWeight = FontWeight.Bold)
        Text(opinionMeaning(opinion), style = MaterialTheme.typography.bodyMedium)
        if (raw != null && raw != opinion) {
            Text(stringResource(R.string.audits_coa_wording, raw), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun OpinionLabel(opinion: String) {
    Text(opinionName(opinion).uppercase(), style = Eyebrow, color = toneColor(opinion), fontWeight = FontWeight.Bold)
}

/** A label and its amount on one line, with an optional note (a change, a rate) under the amount. */
@Composable
private fun Figure(label: String, value: String, note: String? = null) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp).semantics(mergeDescendants = true) {}, verticalAlignment = Alignment.Top) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        Column(horizontalAlignment = Alignment.End) {
            Text(value, style = MaterialTheme.typography.labelLarge)
            if (note != null) Text(note, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/**
 * One finding, laid out for reading (Audits.formatFinding): the lead, its
 * "(a) … (b) …" parts as a hanging list, long ones folded behind "Show more",
 * a note when the text lost words in extraction, then the amount it mentions
 * and its page in the COA report.
 */
@Composable
private fun FindingRow(
    label: String?,
    text: String,
    amount: Double?,
    page: Int?,
    pdf: String? = null,
    recommendation: String? = null,
    context: String? = null,
    cut: Boolean = false,
) {
    val finding = remember(text) { Audits.formatFinding(text) }
    val long = finding.lead.length + finding.items.sumOf { it.text.length } > FOLD_CHARS || finding.items.size > FOLD_ITEMS ||
        (context?.length ?: 0) > 0
    var open by rememberSaveable(text) { mutableStateOf(false) }
    val folded = long && !open
    val ctx = LocalContext.current
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        label?.let { Text(it.uppercase(), style = Eyebrow, color = MaterialTheme.colorScheme.primary) }
        if (finding.lead.isNotEmpty()) {
            Text(
                finding.lead + if (cut && finding.items.isEmpty()) "…" else "",
                style = MaterialTheme.typography.bodyMedium,
                maxLines = if (folded) 5 else Int.MAX_VALUE,
                overflow = TextOverflow.Ellipsis,
            )
        }
        val items = if (folded) finding.items.take(2) else finding.items
        items.forEach { item ->
            Row(Modifier.fillMaxWidth().padding(start = 4.dp)) {
                Text(item.marker, Modifier.padding(end = 8.dp), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                Text(item.text, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, maxLines = if (folded) 3 else Int.MAX_VALUE, overflow = TextOverflow.Ellipsis)
            }
        }
        if (!folded) {
            context?.takeIf { it.isNotBlank() }?.let {
                Text(stringResource(R.string.audits_finding_context, it.trim()), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            recommendation?.takeIf { it.isNotBlank() }?.let {
                Text(stringResource(R.string.audits_recommendation, it.trim()), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (long) {
            val more = finding.items.size - items.size
            LinkText(
                when {
                    !folded -> stringResource(R.string.audits_show_less)
                    more > 0 -> stringResource(R.string.audits_show_more_parts, more)
                    else -> stringResource(R.string.audits_show_more)
                },
                if (folded) LinkKind.Expand else LinkKind.Collapse,
                { open = !open },
            )
        }
        if (finding.damaged) {
            Text(
                stringResource(R.string.audits_text_damaged),
                Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainerHigh).padding(horizontal = 10.dp, vertical = 6.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (amount != null) {
                Text(
                    stringResource(R.string.audits_amount_mentioned, Audits.peso(amount)),
                    Modifier.weight(1f),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            } else {
                Box(Modifier.weight(1f))
            }
            if (page != null) {
                if (pdf != null) {
                    LinkText(stringResource(R.string.audits_report_page, page), LinkKind.External, { ctx.openUrl(pdf) })
                } else {
                    Text(stringResource(R.string.audits_report_page, page), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
}

/** Findings longer than this, or with more parts than [FOLD_ITEMS], open folded. */
private const val FOLD_CHARS = 420
private const val FOLD_ITEMS = 3

/** The source credit, with a link to the same page on audits.bettergov.ph. */
@Composable
private fun AuditsCredit(openSite: () -> Unit) {
    Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        LinkText(stringResource(R.string.audits_open_site), LinkKind.External, openSite)
        Text(stringResource(R.string.audits_credit), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun toneColor(opinion: String): Color = when (Audits.tone(opinion)) {
    Audits.Tone.Clean -> EdUp
    Audits.Tone.Caution -> EdWarn
    Audits.Tone.Bad -> EdDown
    Audits.Tone.None -> MaterialTheme.colorScheme.onSurfaceVariant
}

@Composable
private fun opinionName(opinion: String): String = when (opinion) {
    "Unmodified" -> stringResource(R.string.audits_op_unmodified)
    "Qualified" -> stringResource(R.string.audits_op_qualified)
    "Adverse" -> stringResource(R.string.audits_op_adverse)
    "Disclaimer" -> stringResource(R.string.audits_op_disclaimer)
    "Not Audited" -> stringResource(R.string.audits_op_not_audited)
    else -> opinion
}

@Composable
private fun opinionMeaning(opinion: String): String = when (opinion) {
    "Unmodified" -> stringResource(R.string.audits_op_unmodified_means)
    "Qualified" -> stringResource(R.string.audits_op_qualified_means)
    "Adverse" -> stringResource(R.string.audits_op_adverse_means)
    "Disclaimer" -> stringResource(R.string.audits_op_disclaimer_means)
    else -> stringResource(R.string.audits_op_other_means)
}

@Composable
private fun typeName(type: String): String = when (type) {
    "province" -> stringResource(R.string.audits_type_province)
    "city" -> stringResource(R.string.audits_type_city)
    "municipality" -> stringResource(R.string.audits_type_municipality)
    else -> Audits.typeLabel(type)
}

@Composable
private fun opinionSummary(opinions: Map<String, Int>): String? {
    val parts = Audits.OPINIONS.mapNotNull { o -> opinions[o]?.takeIf { it > 0 }?.let { "$it " + opinionName(o).lowercase(Locale.ROOT) } }
    return parts.joinToString(", ").ifEmpty { null }
}

private fun count(n: Int) = "%,d".format(Locale.US, n)

private fun percent(n: Int, total: Int) = if (total <= 0) "—" else String.format(Locale.US, "%.0f%%", n * 100.0 / total)

private fun rate(pct: Double) = String.format(Locale.US, "%.1f%%", pct)
