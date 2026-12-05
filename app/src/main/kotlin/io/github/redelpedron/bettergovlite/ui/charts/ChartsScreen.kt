package io.github.redelpedron.bettergovlite.ui.charts

import androidx.compose.foundation.clickable
import io.github.redelpedron.bettergovlite.ui.common.LinkKind
import io.github.redelpedron.bettergovlite.ui.common.TextWithIcon
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.redelpedron.bettergovlite.R
import io.github.redelpedron.bettergovlite.data.BetterGovApi
import io.github.redelpedron.bettergovlite.data.Budget
import io.github.redelpedron.bettergovlite.ui.common.BarList
import io.github.redelpedron.bettergovlite.ui.common.ChartPoint
import io.github.redelpedron.bettergovlite.ui.common.ColumnChart
import io.github.redelpedron.bettergovlite.ui.common.DivergingBars
import io.github.redelpedron.bettergovlite.ui.common.ErrorBox
import io.github.redelpedron.bettergovlite.ui.common.HeroList
import io.github.redelpedron.bettergovlite.ui.common.LoaderViewModel
import io.github.redelpedron.bettergovlite.ui.common.LoadingBox
import io.github.redelpedron.bettergovlite.ui.common.SectionCard
import io.github.redelpedron.bettergovlite.ui.common.UiState

/*
 * Charts: the budget in pictures, drawn natively from People's Budget
 * (CC BY 4.0, credited under each chart). Only licensed sources are charted
 * here; visualizations.bettergov.ph has no license yet, so its pages stay
 * links in More from BetterGov. Each chart loads and fails on its own.
 */

@Composable
fun ChartsScreen(
    api: BetterGovApi,
    gaa: LoaderViewModel<List<Budget.GaaYearTotal>>,
    onProjects: () -> Unit,
    onMore: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val nep = viewModel(key = "nepOverview") { LoaderViewModel<Budget.NepOverview> { api.nepOverview() } }
    val gaaState by gaa.state.collectAsStateWithLifecycle()
    val nepState by nep.state.collectAsStateWithLifecycle()
    ChartsContent(gaaState, nepState, gaa::refresh, nep::refresh, onProjects, onMore, modifier)
}

/** The screen without its loaders, so tests can render it from fixed data. */
@Composable
fun ChartsContent(
    gaa: UiState<List<Budget.GaaYearTotal>>,
    nep: UiState<Budget.NepOverview>,
    retryGaa: () -> Unit,
    retryNep: () -> Unit,
    onProjects: () -> Unit,
    onMore: () -> Unit,
    modifier: Modifier = Modifier,
) {
    HeroList(
        title = stringResource(R.string.charts_title),
        subtitle = stringResource(R.string.charts_intro),
        modifier = modifier,
    ) {
        chart("gaa", R.string.charts_gaa_title, gaa, retryGaa) { years ->
            val points = Charts.gaaYears(years)
            if (points.isEmpty()) return@chart
            Note(stringResource(R.string.charts_gaa_sub))
            ColumnChart(points, Modifier.padding(top = 8.dp))
            Credit()
        }
        chart("nepChanges", R.string.charts_nep_changes_title, nep, retryNep) { o ->
            val points = Charts.biggestChanges(o.departments)
            if (points.isEmpty()) return@chart
            Note(stringResource(R.string.charts_nep_changes_sub))
            DivergingBars(points, Modifier.padding(top = 8.dp))
            Credit()
        }
        chart("nepLargest", R.string.charts_nep_largest_title, nep, retryNep) { o ->
            val points = Charts.largest(o.departments)
            if (points.isEmpty()) return@chart
            Note(stringResource(R.string.charts_nep_largest_sub))
            BarList(points, Modifier.padding(top = 8.dp))
            Credit()
        }
        item(key = "projects") {
            Spacer(Modifier.height(12.dp))
            SectionCard(stringResource(R.string.charts_projects_title)) {
                Note(stringResource(R.string.charts_projects_sub))
                LinkRow(stringResource(R.string.charts_projects_open), onProjects)
            }
        }
        item(key = "more") {
            Spacer(Modifier.height(12.dp))
            SectionCard(stringResource(R.string.charts_more_title)) {
                Note(stringResource(R.string.charts_more_sub))
                LinkRow(stringResource(R.string.charts_more_open), onMore)
            }
        }
    }
}

/** One chart card: its own spinner or error, so one failed source leaves the others. */
private fun <T> LazyListScope.chart(
    key: String,
    title: Int,
    state: UiState<T>,
    retry: () -> Unit,
    body: @Composable (T) -> Unit,
) = item(key = key) {
    Spacer(Modifier.height(12.dp))
    SectionCard(stringResource(title)) {
        when (state) {
            is UiState.Success -> body(state.data)
            is UiState.Failure -> ErrorBox(state.error, retry, Modifier.heightIn(min = 200.dp))
            else -> LoadingBox(Modifier.height(150.dp))
        }
    }
}

@Composable
private fun Note(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun Credit() {
    Text(
        stringResource(R.string.budget_credit),
        Modifier.padding(top = 10.dp),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun LinkRow(text: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TextWithIcon(text, LinkKind.Inside, MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
    }
}

/** Turns People's Budget rows into chart points. Pure, so it is unit tested. */
object Charts {
    /** Enacted totals, oldest first; short year labels when there are many years. */
    fun gaaYears(years: List<Budget.GaaYearTotal>): List<ChartPoint> {
        val rows = years.filter { it.amount > 0 }.sortedBy { it.year }
        val short = rows.size > 8
        return rows.map {
            ChartPoint(if (short) "'" + (it.year % 100).toString().padStart(2, '0') else it.year.toString(), it.amount.toDouble(), Budget.shortPeso(it.amount))
        }
    }

    /** The [n] biggest increases, then the [n] biggest cuts, against the FY2026 baseline. */
    fun biggestChanges(departments: List<Budget.NepRow>, n: Int = 5): List<ChartPoint> {
        val rows = departments.filter { !it.isRemainder && it.label.isNotBlank() }
        val up = rows.filter { it.delta > 0 }.sortedByDescending { it.delta }.take(n)
        val down = rows.filter { it.delta < 0 }.sortedBy { it.delta }.take(n)
        return (up + down).map { ChartPoint(it.label, it.delta.toDouble(), signed(it.delta)) }
    }

    /** The [n] largest departments in the proposal. */
    fun largest(departments: List<Budget.NepRow>, n: Int = 8): List<ChartPoint> =
        departments.filter { !it.isRemainder && it.amount > 0 && it.label.isNotBlank() }
            .sortedByDescending { it.amount }.take(n)
            .map { ChartPoint(it.label, it.amount.toDouble(), Budget.shortPeso(it.amount)) }

    fun signed(n: Long): String = (if (n > 0) "+" else "") + Budget.shortPeso(n)
}
