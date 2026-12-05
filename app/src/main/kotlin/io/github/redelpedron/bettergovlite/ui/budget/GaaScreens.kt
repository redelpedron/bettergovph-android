package io.github.redelpedron.bettergovlite.ui.budget

import androidx.compose.material3.minimumInteractiveComponentSize
import io.github.redelpedron.bettergovlite.ui.theme.Eyebrow
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.foundation.layout.padding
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.size
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.redelpedron.bettergovlite.R
import io.github.redelpedron.bettergovlite.data.Budget
import io.github.redelpedron.bettergovlite.ui.common.ErrorBox
import io.github.redelpedron.bettergovlite.ui.common.HeroBand
import io.github.redelpedron.bettergovlite.ui.common.HeroStat
import io.github.redelpedron.bettergovlite.ui.common.Hint
import io.github.redelpedron.bettergovlite.ui.common.LoadingBox
import io.github.redelpedron.bettergovlite.ui.common.Pill
import io.github.redelpedron.bettergovlite.ui.common.PillRow
import io.github.redelpedron.bettergovlite.ui.common.QueryViewModel
import io.github.redelpedron.bettergovlite.ui.common.SearchField
import io.github.redelpedron.bettergovlite.ui.common.SectionCard
import io.github.redelpedron.bettergovlite.ui.common.HeroPending
import io.github.redelpedron.bettergovlite.ui.common.UiState
import io.github.redelpedron.bettergovlite.ui.common.openUrl
import java.util.Locale
import io.github.redelpedron.bettergovlite.ui.common.LinkKind
import io.github.redelpedron.bettergovlite.ui.common.LinkText
import io.github.redelpedron.bettergovlite.ui.common.loadingRow
import io.github.redelpedron.bettergovlite.ui.common.errorRow

private fun count(n: Long) = "%,d".format(Locale.US, n)

private fun percent(f: Double) = String.format(Locale.US, if (f >= 0.1) "%.0f%%" else "%.1f%%", f * 100)

/** Enacted budgets, FY2020–2026: one year's national total and departments, the trend, and a program search. */
@Composable
fun GaaScreen(
    vm: GaaViewModel,
    search: QueryViewModel<Int, Budget.GaaProgram>,
    openDepartment: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val year by vm.year.collectAsStateWithLifecycle()
    val snapshot by vm.snapshot.collectAsStateWithLifecycle()
    val national by vm.national.collectAsStateWithLifecycle()
    val query by search.query.collectAsStateWithLifecycle()
    val results by search.results.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item(key = "hero") {
            HeroBand(stringResource(R.string.gaa_title), stringResource(R.string.gaa_subtitle)) {
                PillRow {
                    Budget.GAA_YEARS.reversed().forEach { y ->
                        Pill("FY$y", y == year) {
                            vm.selectYear(y)
                            search.onFilterChange(y)
                        }
                    }
                }
                SearchField(query, search::onQueryChange, stringResource(R.string.gaa_try), label = stringResource(R.string.gaa_search_hint))
                val total = (snapshot as? UiState.Success)?.data?.total
                if (total != null) {
                    val prev = (national as? UiState.Success)?.data?.firstOrNull { it.year == year - 1 }?.amount
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HeroStat(Budget.shortPeso(total.amount), stringResource(R.string.gaa_total, year), Modifier.weight(1f))
                        HeroStat(count(total.lineItems), stringResource(R.string.gaa_line_items), Modifier.weight(1f))
                        if (prev != null && prev > 0) {
                            val change = (total.amount - prev).toDouble() / prev
                            HeroStat(
                                (if (change >= 0) "+" else "−") + percent(kotlin.math.abs(change)),
                                stringResource(R.string.gaa_vs_year, year - 1),
                                Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }

        if (query.trim().length >= 2) {
            when (val r = results) {
                UiState.Idle, UiState.Loading -> loadingRow(key = "__search_loading__", compact = true)
                is UiState.Failure -> errorRow(r.error, search::retry, key = "__search_error__", compact = true)
                is UiState.Success -> {
                    if (r.data.isEmpty()) item { Hint(stringResource(R.string.search_no_results, query.trim())) }
                    item(key = "results") {
                        SectionCard(stringResource(R.string.gaa_programs_matching, year)) {
                            r.data.forEachIndexed { i, p ->
                                if (i > 0) HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                                ProgramRow(p, year, showDepartment = true) { p.departmentId?.let(openDepartment) }
                            }
                        }
                    }
                }
            }
        } else {
            (national as? UiState.Success)?.data?.let { years ->
                item(key = "trend") {
                    SectionCard(stringResource(R.string.gaa_trend)) {
                        val max = years.maxOf { it.amount }.coerceAtLeast(1)
                        years.forEach { t ->
                            Bar("FY${t.year}", Budget.shortPeso(t.amount), t.amount.toFloat() / max, highlight = t.year == year) {
                                vm.selectYear(t.year)
                                search.onFilterChange(t.year)
                            }
                        }
                    }
                }
            }
            when (val s = snapshot) {
                UiState.Idle, UiState.Loading -> loadingRow(compact = true)
                is UiState.Failure -> errorRow(s.error, vm::retry, compact = true)
                is UiState.Success -> item(key = "departments-$year") {
                    SectionCard(stringResource(R.string.gaa_departments, year)) {
                        val max = s.data.departments.maxOfOrNull { it.amount }?.coerceAtLeast(1) ?: 1
                        s.data.departments.forEach { d ->
                            Bar(
                                d.description.orEmpty(),
                                Budget.shortPeso(d.amount) + (d.share?.let { " · " + percent(it) } ?: ""),
                                d.amount.toFloat() / max,
                            ) { d.id?.let(openDepartment) }
                        }
                    }
                }
            }
        }
        item(key = "credit") { Credit { context.openUrl(Budget.SITE + "/gaa") } }
    }
}

/** One department's enacted budget: totals by year, expense classes, agencies and programs. */
@Composable
fun GaaDepartmentScreen(vm: GaaDepartmentViewModel, id: String, modifier: Modifier = Modifier) {
    val detail by vm.detail.collectAsStateWithLifecycle()
    val year by vm.year.collectAsStateWithLifecycle()
    val query by vm.query.collectAsStateWithLifecycle()
    val programs by vm.programs.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val listState = rememberLazyListState()
    val nearEnd by remember {
        derivedStateOf {
            val last = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            last >= listState.layoutInfo.totalItemsCount - 3
        }
    }
    LaunchedEffect(nearEnd, programs.next) { if (nearEnd) vm.loadMore() }

    when (val d = detail) {
        UiState.Idle, UiState.Loading, is UiState.Failure -> HeroPending(d, vm::loadDetail, modifier, subtitle = stringResource(R.string.gaa_department_subtitle))
        is UiState.Success -> {
            val dept = d.data
            LazyColumn(modifier.fillMaxSize(), state = listState, contentPadding = PaddingValues(bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                item(key = "hero") {
                    HeroBand(dept.department.description, stringResource(R.string.gaa_department_subtitle)) {
                        PillRow { Budget.GAA_YEARS.reversed().forEach { y -> Pill("FY$y", y == year) { vm.selectYear(y) } } }
                        val t = dept.yearlyTotals.firstOrNull { it.year == year }
                        if (t != null) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                HeroStat(Budget.shortPeso(t.amount), stringResource(R.string.gaa_total, year), Modifier.weight(1f))
                                HeroStat(count(t.lineItems), stringResource(R.string.gaa_line_items), Modifier.weight(1f))
                            }
                        }
                    }
                }
                item(key = "trend") {
                    SectionCard(stringResource(R.string.gaa_trend)) {
                        val max = dept.yearlyTotals.maxOfOrNull { it.amount }?.coerceAtLeast(1) ?: 1
                        dept.yearlyTotals.forEach { t ->
                            Bar("FY${t.year}", Budget.shortPeso(t.amount), t.amount.toFloat() / max, highlight = t.year == year) { vm.selectYear(t.year) }
                        }
                    }
                }
                if (dept.expenseClasses.isNotEmpty()) item(key = "classes") {
                    SectionCard(stringResource(R.string.gaa_expense_classes, year)) {
                        val max = dept.expenseClasses.maxOf { it.amount(year) }.coerceAtLeast(1)
                        dept.expenseClasses.sortedByDescending { it.amount(year) }.forEach { c ->
                            Bar(c.name, Budget.shortPeso(c.amount(year)), c.amount(year).toFloat() / max)
                        }
                    }
                }
                val agencies = dept.agencies.filter { it.amount(year) > 0 }.sortedByDescending { it.amount(year) }
                if (agencies.size > 1) item(key = "agencies") {
                    SectionCard(stringResource(R.string.gaa_agencies, year)) {
                        val max = agencies.first().amount(year).coerceAtLeast(1)
                        agencies.forEach { a -> Bar(a.description, Budget.shortPeso(a.amount(year)), a.amount(year).toFloat() / max) }
                    }
                }
                item(key = "programs-head") {
                    SectionCard(stringResource(R.string.gaa_programs, year)) {
                        SearchField(query, vm::onQueryChange, stringResource(R.string.gaa_programs_hint))
                        if (programs.matched != null) {
                            Text(
                                stringResource(R.string.gaa_programs_matched, count(programs.matched!!), Budget.shortPeso(programs.matchedAmount ?: 0)),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                items(programs.items, key = { (it.key ?: it.name) + it.agencyId }) { p ->
                    Column(Modifier.padding(horizontal = 12.dp)) {
                        ProgramRow(p, year, showDepartment = false, onClick = null)
                        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
                item(key = "programs-foot") {
                    Box(Modifier.fillMaxWidth().padding(8.dp), contentAlignment = Alignment.Center) {
                        when {
                            programs.loading -> CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
                            programs.error != null -> TextButton(onClick = vm::retryPrograms) { Text(stringResource(R.string.projects_more_failed)) }
                            programs.items.isEmpty() -> Hint(stringResource(R.string.gaa_programs_none))
                        }
                    }
                }
                item(key = "credit") { Credit { context.openUrl(Budget.SITE + "/d/" + id) } }
            }
        }
    }
}

@Composable
private fun ProgramRow(p: Budget.GaaProgram, year: Int, showDepartment: Boolean, onClick: (() -> Unit)?) {
    Row(
        Modifier.fillMaxWidth().then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier).padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            if (showDepartment && p.department != null) {
                Text(p.department.uppercase(), style = Eyebrow, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Text(p.name, style = MaterialTheme.typography.bodyMedium, maxLines = 3, overflow = TextOverflow.Ellipsis)
        }
        Text(
            Budget.shortPeso(p.amount(year)),
            Modifier.padding(start = 8.dp),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

/** A labelled amount over a thin bar of its share of the largest. */
@Composable
internal fun Bar(label: String, value: String, fraction: Float, highlight: Boolean = false, onClick: (() -> Unit)? = null) {
    val primary = MaterialTheme.colorScheme.primary
    Column(
        Modifier.minimumInteractiveComponentSize().fillMaxWidth().then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier).padding(vertical = 5.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                label,
                Modifier.weight(1f),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (highlight) FontWeight.Bold else FontWeight.Normal,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(value, Modifier.padding(start = 8.dp), style = MaterialTheme.typography.labelMedium, fontWeight = if (highlight) FontWeight.Bold else FontWeight.Normal)
        }
        Box(Modifier.fillMaxWidth().height(4.dp).clip(MaterialTheme.shapes.extraSmall).background(MaterialTheme.colorScheme.surfaceContainerHigh)) {
            Box(
                Modifier.fillMaxWidth(fraction.coerceIn(0.005f, 1f)).height(4.dp)
                    .background(if (highlight || onClick == null) primary else primary.copy(alpha = 0.7f)),
            )
        }
    }
}

/** The People's Budget credit, with a link to the same page on the site. */
@Composable
internal fun Credit(openSite: () -> Unit) {
    Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        LinkText(stringResource(R.string.budget_open_site), LinkKind.External, openSite)
        Text(stringResource(R.string.budget_credit), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
