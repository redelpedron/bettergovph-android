package io.github.redelpedron.bettergovlite.ui.government

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import io.github.redelpedron.bettergovlite.R
import io.github.redelpedron.bettergovlite.data.Budget
import io.github.redelpedron.bettergovlite.data.GovGuide
import io.github.redelpedron.bettergovlite.ui.common.Attribution
import io.github.redelpedron.bettergovlite.ui.common.HeroList
import io.github.redelpedron.bettergovlite.ui.common.HeroStat
import io.github.redelpedron.bettergovlite.ui.common.LinkKind
import io.github.redelpedron.bettergovlite.ui.common.LinkText
import io.github.redelpedron.bettergovlite.ui.common.SectionHeader
import io.github.redelpedron.bettergovlite.ui.common.TextWithIcon
import io.github.redelpedron.bettergovlite.ui.common.openUrl
import io.github.redelpedron.bettergovlite.ui.theme.Eyebrow
import io.github.redelpedron.bettergovlite.ui.theme.LocalEd

/*
 * Two reading pages in the Government tab, from bettergov.ph's copies in the
 * app: Government at a glance (/government/overview) and Salary grades
 * (/government/salary-grade). Text is shown as the site words it.
 */

/** How government is organized, with each branch opening its part of the directory. */
@Composable
fun GlanceScreen(data: GovGuide.Overview, onSection: (String) -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    HeroList(data.title, data.lede, modifier) {
        item(key = "structure") {
            SectionHeader(stringResource(R.string.glance_structure))
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(data.structure.first(), style = MaterialTheme.typography.titleMedium)
                data.structure.drop(1).forEach { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
        }
        item(key = "branchesHeader") { SectionHeader(stringResource(R.string.glance_branches)) }
        items(data.branches, key = { "b" + it.number }) { b ->
            Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(b.number, style = Eyebrow, color = LocalEd.current.red)
                Text(b.title, style = MaterialTheme.typography.headlineSmall)
                Text(b.summary, style = MaterialTheme.typography.bodyMedium)
                Text(b.basis.uppercase(), style = Eyebrow, color = MaterialTheme.colorScheme.onSurfaceVariant)
                GovGuide.sectionFor(b.href)?.let { id -> LinkText(b.action, LinkKind.Inside, { onSection(id) }) }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
        item(key = "commissions") {
            SectionHeader(stringResource(R.string.glance_commissions))
            Text(data.commissionsIntro, Modifier.padding(16.dp), style = MaterialTheme.typography.bodyMedium)
        }
        items(data.commissions, key = { "c" + it.acronym }) { c ->
            Row(
                Modifier.fillMaxWidth().clickable { GovGuide.sectionFor(c.href)?.let(onSection) }.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(c.acronym, Modifier.padding(end = 12.dp), style = Eyebrow, color = LocalEd.current.red)
                TextWithIcon(c.name, LinkKind.Inside, MaterialTheme.typography.titleSmall, Modifier.weight(1f))
            }
            HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
        }
        item(key = "local") {
            SectionHeader(stringResource(R.string.glance_local) + " · " + data.localMeta)
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(data.localIntro, style = MaterialTheme.typography.bodyMedium)
                data.localCounts.chunked(2).forEach { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        pair.forEach { c ->
                            Column(Modifier.weight(1f).semantics(mergeDescendants = true) {}) {
                                Text(c.value, style = MaterialTheme.typography.headlineSmall)
                                Text(c.label.uppercase(), style = Eyebrow, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        if (pair.size == 1) Column(Modifier.weight(1f)) {}
                    }
                }
                LinkText(stringResource(R.string.glance_browse_lgus), LinkKind.Inside, { onSection("lgu") })
            }
        }
        item(key = "sources") {
            SectionHeader(stringResource(R.string.glance_sources) + " · " + data.sourcesMeta)
            Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                Text(data.sources, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                data.sourceLinks.forEach { l -> LinkText(l.label, LinkKind.External, { context.openUrl(l.url) }) }
            }
            Attribution(source = null)
        }
    }
}

/** The DBM salary schedule: each grade's range and example positions; tap a grade for its eight steps. */
@Composable
fun SalaryScreen(data: GovGuide.Data, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var open by rememberSaveable { mutableStateOf<Int?>(null) }
    HeroList(
        stringResource(R.string.salary_title),
        stringResource(R.string.salary_lede),
        modifier,
        hero = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HeroStat(Budget.peso(data.highest), stringResource(R.string.salary_highest), Modifier.weight(1f))
                HeroStat(Budget.peso(data.lowest), stringResource(R.string.salary_lowest), Modifier.weight(1f))
            }
        },
    ) {
        item(key = "about") {
            SectionHeader(stringResource(R.string.salary_about))
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.salary_about_body), style = MaterialTheme.typography.bodyMedium)
                Text(stringResource(R.string.salary_source), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                LinkText(stringResource(R.string.salary_source_link), LinkKind.External, { context.openUrl(SALARY_SOURCE) })
            }
            SectionHeader(stringResource(R.string.salary_schedule))
        }
        items(data.grades, key = { it.grade }) { g ->
            val isOpen = open == g.grade
            val range = listOfNotNull(g.low, g.high).distinct().joinToString(" – ") { Budget.peso(it) }
            Column(
                Modifier.fillMaxWidth()
                    .clickable(onClickLabel = stringResource(if (isOpen) R.string.a11y_collapse else R.string.a11y_expand)) { open = if (isOpen) null else g.grade }
                    .semantics { stateDescription = range }
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("SG ${g.grade}", Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                    TextWithIcon(range, if (isOpen) LinkKind.Collapse else LinkKind.Expand, MaterialTheme.typography.labelMedium)
                }
                g.examples?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                if (isOpen) {
                    Text(
                        stringResource(R.string.salary_average, Budget.peso(g.average)),
                        Modifier.padding(top = 6.dp),
                        style = MaterialTheme.typography.labelMedium,
                    )
                    g.steps.chunked(4).forEachIndexed { row, four ->
                        Row(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            four.forEachIndexed { i, v ->
                                Column(Modifier.weight(1f)) {
                                    Text(stringResource(R.string.salary_step, row * 4 + i + 1).uppercase(), style = Eyebrow, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(v?.let(Budget::peso) ?: "—", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            }
            HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
        }
        item(key = "credit") { Attribution(source = stringResource(R.string.salary_source_short)) }
    }
}

private const val SALARY_SOURCE = "https://www.dbm.gov.ph/wp-content/uploads/Issuances/2025/National-Budget-Circular/NBC-No.-597.pdf"
