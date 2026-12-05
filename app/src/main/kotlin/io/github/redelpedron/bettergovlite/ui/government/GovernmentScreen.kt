package io.github.redelpedron.bettergovlite.ui.government

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.redelpedron.bettergovlite.R
import io.github.redelpedron.bettergovlite.data.DirField
import io.github.redelpedron.bettergovlite.data.DirItem
import io.github.redelpedron.bettergovlite.data.OfflineDirectory
import io.github.redelpedron.bettergovlite.ui.common.Attribution
import io.github.redelpedron.bettergovlite.ui.common.ErrorBox
import io.github.redelpedron.bettergovlite.ui.common.Hint
import io.github.redelpedron.bettergovlite.ui.common.LoaderViewModel
import io.github.redelpedron.bettergovlite.ui.common.LoadingBox
import io.github.redelpedron.bettergovlite.ui.common.SearchField
import io.github.redelpedron.bettergovlite.ui.common.UiState
import io.github.redelpedron.bettergovlite.ui.common.openUrl

/**
 * bettergov.ph/government from the copy bundled in the APK: branches, then
 * records, then one record's people and contacts. Works offline.
 */
@Composable
fun GovernmentScreen(viewModel: LoaderViewModel<List<OfflineDirectory.Section>>, modifier: Modifier = Modifier) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    when (val s = state) {
        UiState.Idle, UiState.Loading -> LoadingBox(modifier)
        is UiState.Failure -> ErrorBox(s.error, viewModel::refresh, modifier)
        is UiState.Success -> Browser(s.data, modifier)
    }
}

@Composable
private fun Browser(sections: List<OfflineDirectory.Section>, modifier: Modifier) {
    var sectionId by rememberSaveable { mutableStateOf<String?>(null) }
    var recordId by rememberSaveable { mutableStateOf<String?>(null) }
    var query by rememberSaveable { mutableStateOf("") }

    val section = sections.firstOrNull { it.id == sectionId }
    val record = recordId?.let { id -> sections.firstNotNullOfOrNull { s -> s.records.firstOrNull { it.id == id } } }

    when {
        record != null -> {
            BackHandler { recordId = null }
            RecordDetail(record, onBack = { recordId = null }, modifier = modifier)
        }
        else -> {
            if (section != null) BackHandler { sectionId = null; query = "" }
            Column(modifier.fillMaxSize()) {
                if (section != null) {
                    BackLink(stringResource(R.string.government_all)) { sectionId = null; query = "" }
                    Text(section.label, Modifier.padding(horizontal = 16.dp), style = MaterialTheme.typography.titleLarge)
                }
                SearchField(query, { query = it }, stringResource(R.string.government_hint))
                val q = query.trim().lowercase()
                if (section == null && q.isEmpty()) {
                    SectionList(sections) { sectionId = it }
                } else {
                    val pool = section?.let { listOf(it) } ?: sections
                    val hits = pool.flatMap { s -> s.records.filter { q.isEmpty() || q in it.searchText }.map { s to it } }
                    if (hits.isEmpty()) {
                        Hint(stringResource(R.string.search_no_results, query.trim()))
                    } else {
                        LazyColumn(Modifier.fillMaxSize()) {
                            items(hits.take(300), key = { it.second.id }) { (s, r) ->
                                RecordRow(r, sectionLabel = if (section == null) s.label else null) { recordId = r.id }
                                HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BackLink(label: String, onClick: () -> Unit) {
    TextButton(onClick = onClick, modifier = Modifier.padding(start = 4.dp)) { Text("‹ $label") }
}

@Composable
private fun SectionList(sections: List<OfflineDirectory.Section>, onPick: (String) -> Unit) {
    LazyColumn(Modifier.fillMaxSize()) {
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
            Text(it.uppercase(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(r.title, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
        r.subtitle?.let {
            Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun RecordDetail(r: OfflineDirectory.Record, onBack: () -> Unit, modifier: Modifier) {
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        BackLink(stringResource(R.string.back), onBack)
        Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            r.subtitle?.let {
                Text(it.uppercase(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(r.title, style = MaterialTheme.typography.titleLarge)
            ItemBody(r.item, depth = 0)
        }
        Attribution(source = null)
    }
}

/** Fields, then groups of child items; big nested groups start collapsed. */
@Composable
private fun ItemBody(item: DirItem, depth: Int) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        item.fields.forEach { FieldView(it) }
        item.groups.forEach { g ->
            var open by rememberSaveable(g.label, g.items.size) { mutableStateOf(depth == 0 && g.items.size <= 12) }
            Text(
                g.label.uppercase() + "  ·  " + g.items.size + if (open) "  ▾" else "  ▸",
                modifier = Modifier.fillMaxWidth().clickable { open = !open }.padding(top = 10.dp, bottom = 4.dp),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
            )
            if (open) {
                g.items.forEach { child ->
                    Column(
                        Modifier.padding(start = if (depth == 0) 0.dp else 8.dp, bottom = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        child.title?.let { Text(it, style = MaterialTheme.typography.titleSmall) }
                        if (depth < 3) ItemBody(child, depth + 1)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FieldView(f: DirField) {
    val context = LocalContext.current
    when (f.kind) {
        DirField.Kind.Role -> Text(f.value, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        DirField.Kind.Phone -> {
            val dial = f.dialable
            if (dial.isEmpty()) {
                LabeledText(f)
            } else {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    dial.forEach { (text, digits) ->
                        AssistChip(onClick = { context.openUrl("tel:$digits") }, label = { Text(text) })
                    }
                }
                val rest = f.value.split(';', ',').map { it.trim() }.filter { p -> p.isNotEmpty() && dial.none { it.first == p } }
                if (rest.isNotEmpty()) LabeledText(f.copy(value = rest.joinToString("; ")))
            }
        }
        DirField.Kind.Email -> AssistChip(onClick = { context.openUrl("mailto:${f.value}") }, label = { Text(f.value) })
        DirField.Kind.Web -> AssistChip(
            onClick = { context.openUrl(if (f.value.startsWith("http")) f.value else "https://${f.value}") },
            label = { Text(f.value.removePrefix("https://").removePrefix("http://")) },
        )
        DirField.Kind.Text -> LabeledText(f)
    }
}

@Composable
private fun LabeledText(f: DirField) {
    Column {
        Text(f.label.uppercase(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(f.value, style = MaterialTheme.typography.bodyMedium)
    }
}
