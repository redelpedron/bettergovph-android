package io.github.redelpedron.bettergovlite.ui.government

import io.github.redelpedron.bettergovlite.ui.common.LeadPortrait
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.redelpedron.bettergovlite.R
import io.github.redelpedron.bettergovlite.ui.common.SavePill
import io.github.redelpedron.bettergovlite.data.SavedItem
import io.github.redelpedron.bettergovlite.data.OfflineDirectory
import io.github.redelpedron.bettergovlite.ui.common.SectionHeader
import io.github.redelpedron.bettergovlite.ui.common.Attribution
import io.github.redelpedron.bettergovlite.ui.common.DirItemBody
import io.github.redelpedron.bettergovlite.ui.common.Hint
import io.github.redelpedron.bettergovlite.ui.common.LoaderViewModel
import io.github.redelpedron.bettergovlite.ui.common.HeroList
import io.github.redelpedron.bettergovlite.ui.common.PersonAvatar
import io.github.redelpedron.bettergovlite.ui.common.Pill
import io.github.redelpedron.bettergovlite.ui.common.PillRow
import io.github.redelpedron.bettergovlite.ui.common.SearchField
import io.github.redelpedron.bettergovlite.ui.common.HeroPending
import io.github.redelpedron.bettergovlite.ui.common.UiState
import io.github.redelpedron.bettergovlite.ui.common.SubPageBack
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.produceState
import io.github.redelpedron.bettergovlite.data.GovGuide
import io.github.redelpedron.bettergovlite.data.Websites
import io.github.redelpedron.bettergovlite.ui.common.LocalOfflineData
import io.github.redelpedron.bettergovlite.ui.common.LinkKind
import io.github.redelpedron.bettergovlite.ui.common.TextWithIcon
import io.github.redelpedron.bettergovlite.ui.theme.Eyebrow

/**
 * bettergov.ph/government from the copy bundled in the APK: branches, then
 * records, then one record's people and contacts. Works offline.
 */
@Composable
fun GovernmentScreen(viewModel: LoaderViewModel<List<OfflineDirectory.Section>>, modifier: Modifier = Modifier) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    when (val s = state) {
        UiState.Idle, UiState.Loading, is UiState.Failure -> HeroPending(s, viewModel::refresh, modifier, title = stringResource(R.string.tab_government), subtitle = stringResource(R.string.government_hero_subtitle))
        is UiState.Success -> Browser(s.data, modifier)
    }
}

@Composable
private fun Browser(sections: List<OfflineDirectory.Section>, modifier: Modifier) {
    var sectionId by rememberSaveable { mutableStateOf<String?>(null) }
    var recordId by rememberSaveable { mutableStateOf<String?>(null) }
    var query by rememberSaveable { mutableStateOf("") }
    // A reading page over the directory: "glance" or "salary"; a branch picked
    // on Government at a glance opens over it, so Back returns to the page.
    var page by rememberSaveable { mutableStateOf<String?>(null) }
    val offline = LocalOfflineData.current
    val websites by produceState<List<Websites.Site>?>(null) {
        value = try {
            offline.websites()
        } catch (_: Exception) {
            null
        }
    }
    val guide by produceState<GovGuide.Data?>(null) {
        value = try {
            offline.govGuide()
        } catch (_: Exception) {
            null
        }
    }

    val pages = rememberSaveableStateHolder()
    val section = sections.firstOrNull { it.id == sectionId }
    val record = recordId?.let { id -> sections.firstNotNullOfOrNull { s -> s.records.firstOrNull { it.id == id } } }

    when {
        record != null -> {
            SubPageBack { recordId = null }
            // House and party-list records are people: their photo goes on the band.
            val person = sections.any { sec -> sec.id in PERSON_SECTIONS && sec.records.any { it.id == record.id } }
            pages.SaveableStateProvider("record-" + record.id) { RecordDetail(record, person, modifier = modifier) }
        }
        section == null && page == PAGE_WEBSITES && websites != null -> {
            SubPageBack { page = null }
            pages.SaveableStateProvider("page-websites") { WebsitesScreen(websites!!, modifier) }
        }
        section == null && page != null && page != PAGE_WEBSITES && guide != null -> {
            SubPageBack { page = null }
            val g = guide!!
            pages.SaveableStateProvider("page-" + page) {
                if (page == PAGE_SALARY) SalaryScreen(g, modifier) else GlanceScreen(g.overview, { sectionId = it }, modifier)
            }
        }
        else -> pages.SaveableStateProvider("list-" + (sectionId ?: "")) {
            SubPageBack(enabled = section != null) { sectionId = null; query = "" }
            val q = query.trim().lowercase()
            HeroList(
                section?.label ?: stringResource(R.string.tab_government),
                if (section == null) stringResource(R.string.government_hero_subtitle) else null,
                modifier,
                hero = {
                    SearchField(query, { query = it }, stringResource(R.string.government_try), label = stringResource(R.string.government_hint))
                    // Branches as quick picks on the band; the full list is below.
                    if (section == null) PillRow { sections.forEach { s -> Pill(s.label) { sectionId = s.id } } }
                },
            ) {
                if (section == null && q.isEmpty()) {
                    if (guide != null) learnList { page = it }
                    sectionList(sections) { sectionId = it }
                } else {
                    val pool = section?.let { listOf(it) } ?: sections
                    val hits = pool.flatMap { s -> s.records.filter { q.isEmpty() || q in it.searchText }.map { s to it } }
                    if (hits.isEmpty()) item { Hint(stringResource(R.string.search_no_results, query.trim())) }
                    items(hits.take(MAX_HITS), key = { it.second.id }) { (s, r) ->
                        RecordRow(r, sectionLabel = if (section == null) s.label else null) { recordId = r.id }
                        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                    }
                    // Say when the list stops short, rather than ending silently.
                    if (hits.size > MAX_HITS) item(key = "__more__") {
                        Hint(stringResource(R.string.government_more, MAX_HITS, hits.size))
                    }
                }
            }
        }
    }
}

private const val PAGE_GLANCE = "glance"
private const val PAGE_SALARY = "salary"
private const val PAGE_WEBSITES = "websites"

/** The reading pages, above the directory's branches. */
private fun LazyListScope.learnList(onPick: (String) -> Unit) {
    item(key = "__learn__") {
        SectionHeader(stringResource(R.string.government_learn))
        listOf(
            Triple(PAGE_GLANCE, R.string.glance_title, R.string.glance_sub),
            Triple(PAGE_SALARY, R.string.salary_title, R.string.salary_sub),
            Triple(PAGE_WEBSITES, R.string.websites_title, R.string.websites_sub),
        ).forEach { (id, title, sub) ->
            Column(
                Modifier.fillMaxWidth().clickable { onPick(id) }.padding(horizontal = 16.dp, vertical = 11.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                TextWithIcon(stringResource(title), LinkKind.Inside, MaterialTheme.typography.bodyLarge)
                Text(stringResource(sub), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
        }
    }
}

private fun LazyListScope.sectionList(sections: List<OfflineDirectory.Section>, onPick: (String) -> Unit) {
    run {
        item(key = "__section__") { SectionHeader(stringResource(R.string.government_sections)) }
        items(sections, key = { it.id }) { s ->
            Row(
                Modifier.fillMaxWidth().clickable { onPick(s.id) }.padding(horizontal = 16.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(s.label, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                Text(
                    s.records.size.toString(),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
        }
        item {
            Hint(stringResource(R.string.government_offline_note))
            Attribution(source = null)
        }
    }
}

@Composable
private fun RecordRow(r: OfflineDirectory.Record, sectionLabel: String?, onClick: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 11.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        sectionLabel?.let {
            Text(it.uppercase(), style = Eyebrow, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(r.title, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
        r.subtitle?.let {
            Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** The most search results listed at once. */
private const val MAX_HITS = 300

/** Directory sections whose records are each one person. */
internal val PERSON_SECTIONS = setOf("house", "partylist")

@Composable
internal fun RecordDetail(r: OfflineDirectory.Record, person: Boolean, modifier: Modifier) {
    HeroList(r.title, r.subtitle, modifier, hero = {
        if (person) PersonAvatar(r.title, role = null, width = LeadPortrait)
        SavePill(SavedItem.office(r))
    }) {
        item {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) { DirItemBody(r.item) }
            Attribution(source = null)
        }
    }
}
