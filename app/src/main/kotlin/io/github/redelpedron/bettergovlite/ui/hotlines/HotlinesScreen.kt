package io.github.redelpedron.bettergovlite.ui.hotlines

import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.redelpedron.bettergovlite.R
import io.github.redelpedron.bettergovlite.ui.common.SaveButton
import io.github.redelpedron.bettergovlite.data.SavedItem
import io.github.redelpedron.bettergovlite.data.Hotlines
import io.github.redelpedron.bettergovlite.ui.common.SectionHeader
import io.github.redelpedron.bettergovlite.ui.common.Attribution
import io.github.redelpedron.bettergovlite.ui.common.Hint
import io.github.redelpedron.bettergovlite.ui.common.OfflineContent
import io.github.redelpedron.bettergovlite.ui.common.GlassCard
import io.github.redelpedron.bettergovlite.ui.common.HeroList
import io.github.redelpedron.bettergovlite.ui.common.Pill
import io.github.redelpedron.bettergovlite.ui.common.PillRow
import io.github.redelpedron.bettergovlite.ui.common.SearchField
import io.github.redelpedron.bettergovlite.ui.common.openUrl
import io.github.redelpedron.bettergovlite.ui.common.ContactChip
import io.github.redelpedron.bettergovlite.ui.common.ContactKind
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role

/**
 * bettergov.ph/philippines/hotlines, read from the copy bundled in the APK,
 * so it works with no signal. Tapping a number opens the dialer (or a text
 * for text lines); nothing is called without the user pressing call.
 */
/** The call icon on the white button of the 911 card, the same in both themes. */
private val CallRed = Color(0xFFC8102E)

@Composable
fun HotlinesScreen(modifier: Modifier = Modifier) {
    OfflineContent(
        { hotlines() },
        modifier,
        title = stringResource(R.string.tab_hotlines),
        subtitle = stringResource(R.string.hotlines_hero_subtitle),
    ) { all -> HotlinesContent(all, modifier) }
}

@Composable
private fun HotlinesContent(all: List<Hotlines.Entry>, modifier: Modifier) {
    val context = LocalContext.current
    var query by rememberSaveable { mutableStateOf("") }
    var group by rememberSaveable { mutableStateOf<Hotlines.Group?>(null) }

    val q = query.trim()
    val shown = all.filter { e ->
        (group == null || e.group == group) &&
            (q.isEmpty() || e.hotline.name.contains(q, true) || e.hotline.description.orEmpty().contains(q, true) ||
                e.hotline.numbers.any { it.contains(q) })
    }

    HeroList(
        stringResource(R.string.tab_hotlines),
        stringResource(R.string.hotlines_hero_subtitle),
        modifier,
        hero = {
            val call911 = stringResource(R.string.a11y_call_number, "911")
            GlassCard(
                Modifier.fillMaxWidth().semantics(mergeDescendants = true) { contentDescription = call911; role = Role.Button },
                onClick = { context.openUrl("tel:911") },
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(stringResource(R.string.hotlines_hero_911), style = MaterialTheme.typography.titleMedium)
                        Text(stringResource(R.string.hotlines_hero_911_note), style = MaterialTheme.typography.bodySmall)
                    }
                    // A solid call button, so the card reads as an action.
                    Box(
                        Modifier.padding(start = 12.dp).size(44.dp).background(Color.White, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(painterResource(R.drawable.ic_call), contentDescription = null, Modifier.size(22.dp), tint = CallRed)
                    }
                }
            }
            SearchField(query, { query = it }, stringResource(R.string.hotlines_try), label = stringResource(R.string.hotlines_hint))
            PillRow {
                Pill(stringResource(R.string.hotlines_all), group == null) { group = null }
                Hotlines.Group.entries.forEach { g -> Pill(g.label, g == group) { group = g } }
            }
        },
    ) {
        if (shown.isEmpty()) item { Hint(stringResource(R.string.search_no_results, q)) }
        // One blue header per group, in the order the groups come.
        shown.groupBy { it.group }.forEach { (g, entries) ->
            // The group is named once, on its strip; critical groups get a red strip.
            item(key = "group-" + g.name) { SectionHeader(g.label, alert = g.critical) }
            items(entries, key = { it.group.name + it.hotline.name }) { e ->
                HotlineRow(e) { context.openUrl(it) }
                HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
            }
        }
        item {
            Hint(stringResource(R.string.hotlines_offline_note, Hotlines.SNAPSHOT))
            Attribution(source = null)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun HotlineRow(entry: Hotlines.Entry, onOpen: (String) -> Unit) {
    val h = entry.hotline
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(h.name, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            SaveButton(SavedItem.hotline(h))
        }
        h.description?.let {
            Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            h.numbers.forEach { number ->
                val action = Hotlines.action(number)
                ContactChip(
                    number,
                    if (action?.isText == true) ContactKind.Text else ContactKind.Call,
                    action?.let { a -> { onOpen(a.uri) } },
                )
            }
        }
    }
}
