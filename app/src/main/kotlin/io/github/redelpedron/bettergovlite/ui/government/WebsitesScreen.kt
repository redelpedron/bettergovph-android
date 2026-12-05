package io.github.redelpedron.bettergovlite.ui.government

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.redelpedron.bettergovlite.R
import io.github.redelpedron.bettergovlite.data.Websites
import io.github.redelpedron.bettergovlite.ui.common.Attribution
import io.github.redelpedron.bettergovlite.ui.common.ContactChip
import io.github.redelpedron.bettergovlite.ui.common.ContactKind
import io.github.redelpedron.bettergovlite.ui.common.HeroList
import io.github.redelpedron.bettergovlite.ui.common.Hint
import io.github.redelpedron.bettergovlite.ui.common.Pill
import io.github.redelpedron.bettergovlite.ui.common.PillRow
import io.github.redelpedron.bettergovlite.ui.common.SearchField
import io.github.redelpedron.bettergovlite.ui.common.SectionHeader
import io.github.redelpedron.bettergovlite.ui.common.openUrl
import io.github.redelpedron.bettergovlite.ui.theme.Eyebrow

/** bettergov.ph/services/websites: official sites of agencies, bureaus, SUCs and posts, searchable offline. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WebsitesScreen(sites: List<Websites.Site>, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var query by rememberSaveable { mutableStateOf("") }
    var type by rememberSaveable { mutableStateOf<String?>(null) }
    // The site's filter order: the biggest groups first.
    val types = remember(sites) { sites.groupingBy { it.type }.eachCount().entries.sortedByDescending { it.value }.map { it.key } }
    val q = query.trim().lowercase()
    val shown = sites.filter { (type == null || it.type == type) && (q.isEmpty() || q in it.searchText) }
    HeroList(
        stringResource(R.string.websites_title),
        stringResource(R.string.websites_lede),
        modifier,
        hero = {
            SearchField(query, { query = it }, stringResource(R.string.websites_try), label = stringResource(R.string.websites_hint))
            PillRow {
                Pill(stringResource(R.string.websites_all, sites.size), selected = type == null) { type = null }
                types.forEach { t -> Pill(Websites.typeLabel(t), selected = type == t) { type = if (type == t) null else t } }
            }
        },
    ) {
        item(key = "__count__") { SectionHeader(stringResource(R.string.websites_count, shown.size, sites.size)) }
        if (shown.isEmpty()) item(key = "__none__") { Hint(stringResource(R.string.search_no_results, query.trim())) }
        items(shown, key = { it.slug + it.type }) { s ->
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    (listOfNotNull(Websites.typeLabel(s.type), s.parent)).joinToString(" · ").uppercase(),
                    style = Eyebrow,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(s.name, style = MaterialTheme.typography.titleSmall)
                s.address?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    s.url?.let { u -> ContactChip(u.removePrefix("https://").removePrefix("http://"), ContactKind.Web, { context.openUrl(u) }) }
                    s.emails.forEach { e -> ContactChip(e, ContactKind.Email, { context.openUrl("mailto:$e") }) }
                }
                if (s.url == null && s.emails.isEmpty()) {
                    Text(stringResource(R.string.websites_none), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                s.contact?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
            }
            HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
        }
        item(key = "__credit__") { Attribution(source = null) }
    }
}
