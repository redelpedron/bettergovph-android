package io.github.redelpedron.bettergovlite.ui.budget

import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.redelpedron.bettergovlite.R
import io.github.redelpedron.bettergovlite.data.Budget
import io.github.redelpedron.bettergovlite.ui.common.HeroBand
import io.github.redelpedron.bettergovlite.ui.common.HeroStat
import io.github.redelpedron.bettergovlite.ui.common.LoaderViewModel
import io.github.redelpedron.bettergovlite.ui.common.SectionCard
import io.github.redelpedron.bettergovlite.ui.common.HeroPending
import io.github.redelpedron.bettergovlite.ui.common.UiState
import io.github.redelpedron.bettergovlite.ui.common.openUrl
import io.github.redelpedron.bettergovlite.ui.theme.EdDown
import io.github.redelpedron.bettergovlite.ui.theme.EdUp
import java.util.Locale


/** The FY2027 National Expenditure Program, set against the FY2026 enacted budget. */
@Composable
fun NepScreen(vm: LoaderViewModel<Budget.NepOverview>, openDepartment: (String) -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    when (val s = vm.state.collectAsStateWithLifecycle().value) {
        UiState.Idle, UiState.Loading, is UiState.Failure -> HeroPending(s, vm::refresh, modifier, title = stringResource(R.string.nep_title), subtitle = stringResource(R.string.nep_subtitle))
        is UiState.Success -> {
            val o = s.data
            LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                item(key = "hero") {
                    HeroBand(stringResource(R.string.nep_title), stringResource(R.string.nep_subtitle)) {
                        NepStats(o.national)
                    }
                }
                nepSection("up", R.string.nep_movers_up, o.moversUp, compact = true, open = { it.id?.let(openDepartment) })
                nepSection("down", R.string.nep_movers_down, o.moversDown, compact = true, open = { it.id?.let(openDepartment) })
                nepSection("departments", R.string.nep_departments, o.departments, open = { it.id?.let(openDepartment) })
                nepSection("classes", R.string.nep_expense_classes, o.expenseClasses)
                nepSection("regions", R.string.nep_regions, o.regions)
                nepSection("programs", R.string.nep_top_programs, o.topPrograms, open = { it.departmentId?.let(openDepartment) })
                nepSection("funds", R.string.nep_top_funds, o.topFunds)
                item(key = "credit") { Credit { context.openUrl(Budget.SITE + "/2027") } }
            }
        }
    }
}

/** One department's FY2027 proposal: agencies, programs, expense classes, regions, funds and the biggest changes. */
@Composable
fun NepDepartmentScreen(vm: LoaderViewModel<Budget.NepDepartment>, id: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    when (val s = vm.state.collectAsStateWithLifecycle().value) {
        UiState.Idle, UiState.Loading, is UiState.Failure -> HeroPending(s, vm::refresh, modifier, subtitle = stringResource(R.string.nep_department_subtitle))
        is UiState.Success -> {
            val d = s.data
            LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                item(key = "hero") {
                    HeroBand(d.department.label, stringResource(R.string.nep_department_subtitle)) { NepStats(d.department) }
                }
                nepSection("up", R.string.nep_programs_up, d.moversUp, compact = true)
                nepSection("down", R.string.nep_programs_down, d.moversDown, compact = true)
                if (d.agencies.size > 1) nepSection("agencies", R.string.nep_agencies, d.agencies)
                nepSection("programs", R.string.nep_programs, d.programs)
                nepSection("classes", R.string.nep_expense_classes, d.expenseClasses)
                nepSection("regions", R.string.nep_regions, d.regions)
                nepSection("funds", R.string.nep_funds, d.funds)
                nepSection("objects", R.string.nep_objects, d.topObjects)
                item(key = "credit") { Credit { context.openUrl(Budget.SITE + "/2027/d/" + id) } }
            }
        }
    }
}

@Composable
private fun NepStats(r: Budget.NepRow) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        HeroStat(Budget.shortPeso(r.amount), stringResource(R.string.nep_proposed), Modifier.weight(1f))
        HeroStat(Budget.pctText(r.pct), stringResource(R.string.nep_vs_2026, Budget.shortPeso(r.baseAmount)), Modifier.weight(1f))
        (r.lineItems ?: r.count)?.let { HeroStat("%,d".format(Locale.US, it), stringResource(R.string.gaa_line_items), Modifier.weight(1f)) }
    }
}

/**
 * A titled card of NEP rows, each with its amount and change from FY2026.
 * Long lists show their first 15 rows until expanded. [compact] rows show the
 * peso change rather than a bar.
 */
private fun LazyListScope.nepSection(
    key: String,
    title: Int,
    rows: List<Budget.NepRow>,
    compact: Boolean = false,
    open: ((Budget.NepRow) -> Unit)? = null,
) {
    if (rows.isEmpty()) return
    item(key = key) {
        var all by rememberSaveable(key) { mutableStateOf(false) }
        SectionCard(stringResource(title)) {
            val max = rows.filterNot { it.isRemainder }.maxOfOrNull { it.amount }?.coerceAtLeast(1) ?: 1
            val shown = if (all) rows else rows.take(15)
            shown.forEach { r ->
                val onClick = open?.let { { it(r) } }
                if (compact) {
                    MoverRow(r, onClick)
                } else {
                    Bar(r.label, Budget.shortPeso(r.amount) + " · " + Budget.pctText(r.pct), r.amount.toFloat() / max, onClick = onClick)
                }
            }
            if (rows.size > shown.size) {
                TextButton(onClick = { all = true }, contentPadding = PaddingValues(0.dp)) {
                    Text(stringResource(R.string.nep_show_all, rows.size))
                }
            }
        }
    }
}

@Composable
private fun MoverRow(r: Budget.NepRow, onClick: (() -> Unit)?) {
    Row(
        Modifier.minimumInteractiveComponentSize().fillMaxWidth().then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier).padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(r.label, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(
                Budget.shortPeso(r.baseAmount) + " → " + Budget.shortPeso(r.amount),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Column(horizontalAlignment = Alignment.End, modifier = Modifier.padding(start = 8.dp)) {
            Text(
                (if (r.delta < 0) "−" else "+") + Budget.shortPeso(kotlin.math.abs(r.delta)),
                style = MaterialTheme.typography.labelLarge,
                color = if (r.delta < 0) EdDown else EdUp,
            )
            Text(Budget.pctText(r.pct), style = MaterialTheme.typography.labelSmall, color = if (r.delta < 0) EdDown else EdUp)
        }
    }
}
