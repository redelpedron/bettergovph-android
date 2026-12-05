package io.github.redelpedron.bettergovlite.ui.budget

import androidx.compose.material3.minimumInteractiveComponentSize
import io.github.redelpedron.bettergovlite.ui.theme.Eyebrow
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.redelpedron.bettergovlite.R
import io.github.redelpedron.bettergovlite.data.Budget
import io.github.redelpedron.bettergovlite.ui.common.HeroBand
import io.github.redelpedron.bettergovlite.ui.common.Hint
import io.github.redelpedron.bettergovlite.ui.common.LoaderViewModel
import io.github.redelpedron.bettergovlite.ui.common.PagedViewModel
import io.github.redelpedron.bettergovlite.ui.common.Pill
import io.github.redelpedron.bettergovlite.ui.common.PillRow
import io.github.redelpedron.bettergovlite.ui.common.SearchField
import io.github.redelpedron.bettergovlite.ui.common.SectionCard
import io.github.redelpedron.bettergovlite.ui.common.HeroPending
import io.github.redelpedron.bettergovlite.ui.common.UiState
import io.github.redelpedron.bettergovlite.ui.common.openUrl

typealias HearingsVm = PagedViewModel<Unit, Budget.Hearing, Unit>

/** The House appropriations hearings, newest first, searchable by title or agency. */
@Composable
fun HearingsScreen(vm: HearingsVm, open: (Budget.Hearing) -> Unit, modifier: Modifier = Modifier) {
    val query by vm.query.collectAsStateWithLifecycle()
    val s by vm.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val list = rememberLazyListState()
    val nearEnd by remember {
        derivedStateOf {
            val last = list.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            last >= list.layoutInfo.totalItemsCount - 3
        }
    }
    LaunchedEffect(nearEnd, s.next) { if (nearEnd) vm.loadMore() }

    LazyColumn(modifier.fillMaxSize(), state = list, contentPadding = PaddingValues(bottom = 12.dp)) {
        item(key = "hero") {
            HeroBand(stringResource(R.string.hearings_title), stringResource(R.string.hearings_subtitle)) {
                SearchField(query, vm::onQueryChange, stringResource(R.string.hearings_try), label = stringResource(R.string.hearings_hint))
            }
        }
        items(s.items, key = { it.videoId }) { h ->
            Column(
                Modifier.fillMaxWidth().clickable { open(h) }.padding(horizontal = 16.dp, vertical = 11.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    listOfNotNull(h.agency, Budget.shortDate(h.date), h.length).joinToString(" · ").uppercase(),
                    style = Eyebrow,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(h.title, style = MaterialTheme.typography.bodyMedium, maxLines = 3, overflow = TextOverflow.Ellipsis)
                if (h.hasRecord && (h.topicCount ?: 0) > 0) {
                    Text(
                        stringResource(R.string.hearings_topics, h.topicCount ?: 0),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
        }
        item(key = "foot") {
            Box(Modifier.fillMaxWidth().padding(8.dp), contentAlignment = Alignment.Center) {
                when {
                    s.loading -> CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
                    s.error != null -> TextButton(onClick = vm::retry) { Text(stringResource(R.string.projects_more_failed)) }
                    s.items.isEmpty() -> Hint(stringResource(R.string.search_no_results, query.trim()))
                }
            }
        }
        item(key = "credit") { Credit { context.openUrl(Budget.SITE + "/hearings") } }
    }
}

/** One hearing's deliberation record: each topic's question, positions, outcome and who said what, with links into the video. */
@Composable
fun HearingScreen(vm: LoaderViewModel<Budget.HearingRecord>, hearing: Budget.Hearing?, videoId: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val youtube = hearing?.youtubeUrl ?: "https://www.youtube.com/watch?v=$videoId"
    when (val s = vm.state.collectAsStateWithLifecycle().value) {
        UiState.Idle, UiState.Loading, is UiState.Failure -> HeroPending(s, vm::refresh, modifier, title = hearing?.title)
        is UiState.Success -> {
            val r = s.data
            LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                item(key = "hero") {
                    HeroBand(
                        r.title ?: hearing?.title ?: "",
                        listOfNotNull(r.agency ?: hearing?.agency, Budget.shortDate(r.date ?: hearing?.date), hearing?.length).joinToString(" · ").ifEmpty { null },
                    ) {
                        PillRow { Pill("▶  " + stringResource(R.string.hearings_watch)) { context.openUrl(youtube) } }
                    }
                }
                if (r.topics.isEmpty()) item(key = "none") { Hint(stringResource(R.string.hearings_no_record)) }
                items(r.topics, key = { "t" + it.index }) { t -> TopicCard(t) { context.openUrl(it) } }
                item(key = "note") { Hint(stringResource(R.string.hearings_note)) }
                item(key = "credit") { Credit { context.openUrl(Budget.SITE + "/hearings/" + videoId) } }
            }
        }
    }
}

@Composable
private fun TopicCard(t: Budget.Topic, open: (String) -> Unit) {
    var thread by rememberSaveable("thread-${t.index}") { mutableStateOf(false) }
    SectionCard(listOfNotNull(t.status, t.timestamp).joinToString(" · ")) {
        Text(t.topic, style = MaterialTheme.typography.titleMedium)
        t.summary?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
        Labeled(R.string.hearings_question, t.question)
        Labeled(R.string.hearings_agency_position, t.agencyPosition)
        t.positions.forEach { p ->
            Text(
                p.who + ": " + p.position,
                style = MaterialTheme.typography.bodySmall,
            )
        }
        Labeled(R.string.hearings_outcome, t.outcome)
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            t.url?.let { u -> LinkLabel("▶ " + (t.timestamp ?: stringResource(R.string.hearings_watch))) { open(u) } }
            if (t.thread.isNotEmpty()) {
                LinkLabel(if (thread) stringResource(R.string.hearings_hide_thread) else stringResource(R.string.hearings_thread, t.thread.size)) { thread = !thread }
            }
        }
        if (thread) {
            t.thread.forEach { m ->
                Column(
                    Modifier.fillMaxWidth()
                        .then(if (m.url != null) Modifier.clickable { open(m.url) } else Modifier)
                        .background(MaterialTheme.colorScheme.surfaceContainerLow, MaterialTheme.shapes.small)
                        .padding(8.dp),
                ) {
                    Text(
                        listOfNotNull(m.timestamp, m.speaker).joinToString(" · "),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(m.said, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
private fun Labeled(label: Int, text: String?) {
    if (text.isNullOrBlank()) return
    Column {
        Text(stringResource(label).uppercase(), style = Eyebrow, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(text, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun LinkLabel(text: String, onClick: () -> Unit) {
    Text(text, Modifier.minimumInteractiveComponentSize().clickable(onClick = onClick).padding(vertical = 4.dp), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
}
