package io.github.redelpedron.bettergovlite.ui.travel

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.unit.dp
import io.github.redelpedron.bettergovlite.R
import io.github.redelpedron.bettergovlite.data.DirItem
import io.github.redelpedron.bettergovlite.data.Visa
import io.github.redelpedron.bettergovlite.ui.common.Attribution
import io.github.redelpedron.bettergovlite.ui.common.DirItemBody
import io.github.redelpedron.bettergovlite.ui.common.OfflineContent
import io.github.redelpedron.bettergovlite.ui.common.SearchField
import io.github.redelpedron.bettergovlite.ui.common.openUrl
import io.github.redelpedron.bettergovlite.ui.common.HeroBand
import io.github.redelpedron.bettergovlite.ui.common.Pill
import io.github.redelpedron.bettergovlite.ui.common.PillRow

/** bettergov.ph/travel/visa and /travel/visa-types, from the copy bundled in the app. */
@Composable
fun TravelScreen(modifier: Modifier = Modifier) {
    OfflineContent({ visa() }, modifier) { data -> TravelContent(data, modifier) }
}

@Composable
private fun TravelContent(data: Visa.Data, modifier: Modifier) {
    var showTypes by rememberSaveable { mutableStateOf(false) }

    Column(modifier.fillMaxSize()) {
        // The visa check's search sits on the band with the tabs.
        var query by rememberSaveable { mutableStateOf("") }
        HeroBand(subtitle = stringResource(R.string.travel_hero_subtitle)) {
            PillRow {
                Pill(stringResource(R.string.travel_check), !showTypes) { showTypes = false }
                Pill(stringResource(R.string.travel_types), showTypes) { showTypes = true }
            }
            if (!showTypes) SearchField(query, { query = it }, stringResource(R.string.travel_search))
        }
        if (showTypes) VisaTypes(data) else VisaCheck(data, query)
    }
}

@Composable
private fun VisaCheck(data: Visa.Data, query: String) {
    val context = LocalContext.current
    var open by rememberSaveable { mutableStateOf<String?>(null) }
    val shown = remember(query) { Visa.filter(data.countries, query) }

    Column {
        LazyColumn(Modifier.fillMaxSize()) {
            item {
                Text(
                    stringResource(R.string.travel_count, shown.size),
                    Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            items(shown, key = { it.name }) { c ->
                val expanded = open == c.name
                Column(
                    Modifier.fillMaxWidth().clickable { open = if (expanded) null else c.name }
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(c.name, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                        StatusBadge(c)
                    }
                    if (expanded) {
                        if (c.policy != null) {
                            DirItemBody(c.policy, depth = 1)
                        } else {
                            Text(data.requiredNote, style = MaterialTheme.typography.bodyMedium)
                            data.requiredUrl?.let { url ->
                                TextButton(onClick = { context.openUrl(url) }) { Text(stringResource(R.string.travel_required_link)) }
                            }
                        }
                    }
                }
                HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
            }
            item {
                Text(
                    stringResource(R.string.travel_not_listed),
                    Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                SectionLabel(stringResource(R.string.travel_policies))
            }
            items(data.policies, key = { "policy-" + it.title }) { p -> ItemCard(p) }
            item { Footer(data.disclaimer, data.policySource, data.policyUpdated) }
        }
    }
}

@Composable
private fun VisaTypes(data: Visa.Data) {
    LazyColumn(Modifier.fillMaxSize()) {
        data.categories.forEach { cat ->
            item(key = "cat-" + cat.name) {
                SectionLabel(cat.name)
                cat.description?.let {
                    Text(it, Modifier.padding(horizontal = 16.dp), style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            items(cat.types, key = { cat.name + "/" + it.title }) { ItemCard(it, collapsed = true) }
        }
        item { Footer(null, data.typesSource, data.typesUpdated) }
    }
}

/** A titled item; [collapsed] items show their body only after a tap. */
@Composable
private fun ItemCard(item: DirItem, collapsed: Boolean = false) {
    var open by rememberSaveable(item.title) { mutableStateOf(!collapsed) }
    Column(
        Modifier.fillMaxWidth().clickable(enabled = collapsed) { open = !open }.padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            (item.title ?: "") + if (collapsed) (if (open) "  ▾" else "  ▸") else "",
            style = MaterialTheme.typography.titleSmall,
        )
        if (open) DirItemBody(item, depth = 1)
    }
    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
}

@Composable
private fun StatusBadge(c: Visa.Country) {
    val (label, color) = when (c.status) {
        Visa.Status.VisaFree -> stringResource(R.string.travel_free) to Color(0xFF1B7F3B)
        Visa.Status.Special -> stringResource(R.string.travel_special) to Color(0xFFB26A00)
        Visa.Status.VisaRequired -> stringResource(R.string.travel_required) to MaterialTheme.colorScheme.error
    }
    Surface(shape = MaterialTheme.shapes.extraSmall, color = color.copy(alpha = 0.12f)) {
        Text(
            label + (c.duration?.let { " · ${it.substringBefore(" (")}" } ?: ""),
            Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            style = MaterialTheme.typography.labelSmall,
            color = color,
        )
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text.uppercase(),
        Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.primary,
    )
}

@Composable
private fun Footer(disclaimer: String?, source: String?, updated: String?) {
    Column(Modifier.padding(top = 8.dp)) {
        disclaimer?.let {
            Text(it, Modifier.padding(horizontal = 16.dp), style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Attribution(
            source = if (source != null && updated != null) stringResource(R.string.travel_source, source, updated) else source,
        )
    }
}
