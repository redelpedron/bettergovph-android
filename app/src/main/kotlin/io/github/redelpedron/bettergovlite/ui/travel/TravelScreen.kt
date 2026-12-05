package io.github.redelpedron.bettergovlite.ui.travel

import androidx.compose.foundation.layout.width
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import io.github.redelpedron.bettergovlite.ui.theme.HeroSubtitle
import io.github.redelpedron.bettergovlite.ui.theme.Eyebrow
import io.github.redelpedron.bettergovlite.ui.common.LocalOfflineData
import io.github.redelpedron.bettergovlite.data.Phrases
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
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
import io.github.redelpedron.bettergovlite.ui.common.HeroList
import io.github.redelpedron.bettergovlite.ui.common.SectionHeader
import io.github.redelpedron.bettergovlite.ui.common.Pill
import io.github.redelpedron.bettergovlite.ui.common.PillRow
import io.github.redelpedron.bettergovlite.ui.theme.EdUp
import io.github.redelpedron.bettergovlite.ui.theme.EdWarn
import io.github.redelpedron.bettergovlite.ui.common.LinkKind
import io.github.redelpedron.bettergovlite.ui.common.TextWithIcon

/** bettergov.ph/travel/visa and /travel/visa-types, from the copy bundled in the app. */
@Composable
fun TravelScreen(modifier: Modifier = Modifier) {
    OfflineContent({ visa() }, modifier, subtitle = stringResource(R.string.travel_hero_subtitle)) { data -> TravelContent(data, modifier) }
}

@Composable
private fun TravelContent(data: Visa.Data, modifier: Modifier) {
    val context = LocalContext.current
    // 0: visa check, 1: visa types, 2: essential phrases.
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val showTypes = tab == 1
    var phraseCategory by rememberSaveable { mutableStateOf<String?>(null) }
    var phraseLang by rememberSaveable { mutableStateOf(Phrases.Lang.English) }
    val offline = LocalOfflineData.current
    val phrases by produceState<List<Phrases.Category>?>(null) {
        value = try {
            offline.phrases()
        } catch (_: Exception) {
            null
        }
    }
    // The visa check's search sits on the band with the tabs.
    var query by rememberSaveable { mutableStateOf("") }
    var open by rememberSaveable { mutableStateOf<String?>(null) }
    val shown = remember(query) { Visa.filter(data.countries, query) }

    HeroList(
        subtitle = stringResource(R.string.travel_hero_subtitle),
        modifier = modifier,
        hero = {
            PillRow {
                Pill(stringResource(R.string.travel_check), tab == 0) { tab = 0 }
                Pill(stringResource(R.string.travel_types), tab == 1) { tab = 1 }
                if (phrases != null) Pill(stringResource(R.string.travel_phrases), tab == 2) { tab = 2 }
            }
            if (tab == 0) SearchField(query, { query = it }, stringResource(R.string.travel_search))
            if (tab == 2) {
                Text(stringResource(R.string.phrases_language), style = MaterialTheme.typography.labelMedium, color = HeroSubtitle)
                PillRow { Phrases.Lang.entries.forEach { l -> Pill(l.label, phraseLang == l) { phraseLang = l } } }
            }
        },
    ) {
        val list = phrases
        if (tab == 2 && list != null) {
            phrasebook(list, phraseCategory, phraseLang) { phraseCategory = it }
        } else if (showTypes) {
            visaTypes(data)
        } else {
            visaCheck(data, shown, open, onToggle = { name -> open = if (open == name) null else name }) { context.openUrl(it) }
        }
    }
}

private fun LazyListScope.visaCheck(
    data: Visa.Data,
    shown: List<Visa.Country>,
    open: String?,
    onToggle: (String) -> Unit,
    openUrl: (String) -> Unit,
) {
    item { SectionHeader(stringResource(R.string.travel_count, shown.size)) }
    items(shown, key = { it.name }) { c ->
        val expanded = open == c.name
        Column(
            Modifier.fillMaxWidth().clickable { onToggle(c.name) }.padding(horizontal = 16.dp, vertical = 10.dp),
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
                        TextButton(onClick = { openUrl(url) }) { Text(stringResource(R.string.travel_required_link)) }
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

private fun LazyListScope.visaTypes(data: Visa.Data) {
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

/** A titled item; [collapsed] items show their body only after a tap. */
@Composable
private fun ItemCard(item: DirItem, collapsed: Boolean = false) {
    var open by rememberSaveable(item.title) { mutableStateOf(!collapsed) }
    Column(
        Modifier.fillMaxWidth().clickable(enabled = collapsed) { open = !open }.padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (collapsed) {
            TextWithIcon(item.title ?: "", if (open) LinkKind.Collapse else LinkKind.Expand, MaterialTheme.typography.titleSmall)
        } else {
            Text(item.title ?: "", style = MaterialTheme.typography.titleSmall)
        }
        if (open) DirItemBody(item, depth = 1)
    }
    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
}

@Composable
private fun StatusBadge(c: Visa.Country) {
    val (label, color) = when (c.status) {
        Visa.Status.VisaFree -> stringResource(R.string.travel_free) to EdUp
        Visa.Status.Special -> stringResource(R.string.travel_special) to EdWarn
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
private fun SectionLabel(text: String) = SectionHeader(text, Modifier.padding(bottom = 6.dp))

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

/** bettergov.ph/travel/communicating: each phrase in English, Tagalog and Bisaya, plus the chosen language. */
private fun LazyListScope.phrasebook(
    data: List<Phrases.Category>,
    category: String?,
    lang: Phrases.Lang,
    onCategory: (String?) -> Unit,
) {
    item(key = "phrases-intro") {
        Text(
            stringResource(R.string.phrases_lede),
            Modifier.padding(16.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        PillRow(Modifier.padding(horizontal = 16.dp).padding(bottom = 12.dp)) {
            Pill(stringResource(R.string.phrases_all), category == null) { onCategory(null) }
            data.forEach { c -> Pill(c.category, category == c.category) { onCategory(if (category == c.category) null else c.category) } }
        }
    }
    data.filter { category == null || it.category == category }.forEach { c ->
        item(key = "phrases-" + c.category) { SectionHeader(c.category) }
        items(c.phrases, key = { "phrase-" + c.category + it.english }) { p ->
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(p.english, style = MaterialTheme.typography.titleSmall)
                PhraseLine(stringResource(R.string.phrases_tagalog), p.tagalog)
                PhraseLine(stringResource(R.string.phrases_bisaya), p.visaya)
                p.foreign(lang)?.let { PhraseLine(lang.label, it) }
            }
            HorizontalDivider(Modifier.padding(horizontal = 16.dp), thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
        }
    }
    item(key = "phrases-credit") { Attribution(source = null) }
}

@Composable
private fun PhraseLine(language: String, text: String) {
    Row(verticalAlignment = Alignment.Top) {
        Text(language.uppercase(), Modifier.width(96.dp).padding(top = 2.dp), style = Eyebrow, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(text, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
    }
}
