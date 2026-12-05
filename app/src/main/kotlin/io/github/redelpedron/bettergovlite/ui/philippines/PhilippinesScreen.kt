package io.github.redelpedron.bettergovlite.ui.philippines

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.redelpedron.bettergovlite.R
import io.github.redelpedron.bettergovlite.data.Philippines
import io.github.redelpedron.bettergovlite.ui.common.Attribution
import io.github.redelpedron.bettergovlite.ui.common.OfflineContent
import io.github.redelpedron.bettergovlite.ui.common.openUrl

private val pages = listOf(R.string.ph_about, R.string.ph_history, R.string.ph_regions, R.string.ph_culture)

/** bettergov.ph/philippines: about, history, regions and culture, from the copy bundled in the app. */
@Composable
fun PhilippinesScreen(modifier: Modifier = Modifier) {
    OfflineContent({ philippines() }, modifier) { data -> PhilippinesContent(data, modifier) }
}

@Composable
private fun PhilippinesContent(data: Philippines.Data, modifier: Modifier) {
    val context = LocalContext.current
    var page by rememberSaveable { mutableIntStateOf(0) }

    Column(modifier.fillMaxSize()) {
        Row(
            Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            pages.forEachIndexed { i, label ->
                FilterChip(page == i, { page = i }, label = { Text(stringResource(label)) })
            }
        }
        LazyColumn(Modifier.fillMaxSize()) {
            when (page) {
                0 -> about(data)
                1 -> history(data) { context.openUrl(it) }
                2 -> regions(data)
                else -> culture(data) { context.openUrl(it) }
            }
            item(key = "footer") { Attribution(source = stringResource(R.string.ph_offline)) }
        }
    }
}

private fun LazyListScope.about(data: Philippines.Data) {
    val a = data.about
    item { Hero(a.hero.eyebrow, a.hero.title, a.hero.description) }
    items(a.factbox.items.values.toList()) { f ->
        Column(Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
            Row {
                Text(f.num, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                Text("  " + f.sub, Modifier.padding(top = 6.dp), style = MaterialTheme.typography.labelMedium)
            }
            Body(f.desc, small = true)
        }
    }
    item {
        Label(a.overview.title)
        a.overview.paragraphs.forEach { Body(it) }
        Label(a.symbols.title)
    }
    items(a.symbols.items.values.toList()) { s -> Card(s.label.uppercase() + "  ·  " + s.title, s.desc) }
    item {
        Label(a.keyInformation.title)
        a.keyInformation.items.values.forEach { KeyValue(it.label, it.value) }
    }
}

private fun LazyListScope.history(data: Philippines.Data, open: (String) -> Unit) {
    val h = data.history
    item { Hero(h.hero.eyebrow, h.hero.title, h.hero.description) }
    item {
        Label(h.intro.title)
        Body(h.intro.body)
    }
    h.eras.forEach { era ->
        item(key = "era-" + era.id) {
            Label(era.yr + "  ·  " + era.title)
            Body(era.blurb, small = true)
        }
        items(data.entries(era), key = { it.id }) { e ->
            Column(Modifier.padding(horizontal = 16.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(e.yr, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                Text(e.title, style = MaterialTheme.typography.titleSmall)
                Text(e.body, style = MaterialTheme.typography.bodyMedium)
                e.sources.mapNotNull { data.historySources[it] }.forEach { SourceLink(it, open) }
            }
            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
        }
    }
    item {
        Label(h.milestones.title)
        Body(h.milestones.declaration)
        Body(h.milestones.recognition)
        Label(h.scholarNote.title)
        Body(h.scholarNote.body, small = true)
        Label(h.sourcesTitle)
        Body(h.sourcesDescription, small = true)
        data.historySources.values.forEach { SourceLink(it, open) }
    }
}

private fun LazyListScope.regions(data: Philippines.Data) {
    val r = data.regions
    item {
        Label(r.sections.regionalOverview.title)
        r.sections.regionalOverview.paragraphs.forEach { Body(it) }
        data.quickFactsTitle?.let { Label(it) }
        data.quickFacts.forEach { KeyValue(it.label, it.value) }
    }
    data.regionGroups.forEach { (island, list) ->
        item(key = "island-$island") { Label(island + "  ·  " + list.size) }
        items(list, key = { it.code }) { reg ->
            Column(Modifier.padding(horizontal = 16.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row {
                    Text(reg.code, Modifier.width(44.dp), style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary)
                    Text(reg.name, style = MaterialTheme.typography.titleSmall)
                }
                Text(
                    stringResource(R.string.ph_region_meta, reg.cap, reg.pop, reg.prov),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(reg.note, style = MaterialTheme.typography.bodyMedium)
            }
            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
        }
    }
    item {
        val langs = r.sidebar.regionalLanguages
        Label(langs.title)
        langs.regions.values.forEach { KeyValue(it.name, it.languages) }
    }
}

private fun LazyListScope.culture(data: Philippines.Data, open: (String) -> Unit) {
    val c = data.culture
    item { Label(stringResource(R.string.ph_languages)) }
    items(c.languages) { (name, where) -> KeyValue(name, where) }
    item { Label(stringResource(R.string.ph_festivals)) }
    items(c.festivals, key = { it.name }) { f -> Card(f.name + "  ·  " + f.month + ", " + f.place, f.body) }
    item { Label(stringResource(R.string.ph_food)) }
    items(c.foods) { (name, body) -> Card(name, body) }
    item {
        Label(stringResource(R.string.ph_sources))
        c.sources.values.forEach { SourceLink(it, open) }
        TextButton(onClick = { open("https://bettergov.ph/philippines/culture") }, Modifier.padding(horizontal = 8.dp)) {
            Text(stringResource(R.string.ph_culture_full))
        }
    }
}

@Composable
private fun Hero(eyebrow: String?, title: String, description: String) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        eyebrow?.let { Text(it.uppercase(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary) }
        Text(title, style = MaterialTheme.typography.headlineSmall)
        Text(description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun Label(text: String) {
    Text(
        text.uppercase(),
        Modifier.padding(start = 16.dp, end = 16.dp, top = 18.dp, bottom = 6.dp),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.primary,
    )
}

@Composable
private fun Body(text: String, small: Boolean = false) {
    Text(
        text,
        Modifier.padding(horizontal = 16.dp, vertical = 3.dp),
        style = if (small) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyMedium,
        color = if (small) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
    )
}

@Composable
private fun Card(title: String, body: String) {
    Column(Modifier.padding(horizontal = 16.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(title, style = MaterialTheme.typography.titleSmall)
        Text(body, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun KeyValue(label: String, value: String) {
    Row(Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
        Text(label, Modifier.weight(0.4f), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
        Text(value, Modifier.weight(0.6f), style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun SourceLink(source: Philippines.Source, open: (String) -> Unit) {
    TextButton(onClick = { open(source.url) }) {
        Text(source.title, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
