package io.github.redelpedron.bettergovlite.ui.budget

import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.redelpedron.bettergovlite.R
import io.github.redelpedron.bettergovlite.data.Budget
import io.github.redelpedron.bettergovlite.data.Special
import io.github.redelpedron.bettergovlite.ui.common.SearchField
import io.github.redelpedron.bettergovlite.ui.common.SpecialStatusNote
import io.github.redelpedron.bettergovlite.ui.common.openUrl
import io.github.redelpedron.bettergovlite.ui.theme.Anton
import io.github.redelpedron.bettergovlite.ui.theme.Inter
import io.github.redelpedron.bettergovlite.ui.theme.JetBrainsMono
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// The campaign page's palette (src/hgab-not-ignorant.css): newsprint, ink, red.
private val Paper = Color(0xFFF3EEE4)
private val Ink = Color(0xFF141414)
private val Red = Color(0xFFD62828)
private val RedDeep = Color(0xFFB3121F)
private val Green = Color(0xFF1A7F37)
private val Grey = Ink.copy(alpha = 0.55f)
private val Faint = Ink.copy(alpha = 0.4f)

/**
 * "We are not ignorant": every inserted and adjusted project in the FY2027
 * House bill, styled after the site's campaign page, with filters the web
 * page doesn't have. Rows open their record on budget.bettergov.ph.
 */
@Composable
fun ChangesListScreen(snapshot: Special.Snapshot<Budget.ChangesList>, modifier: Modifier = Modifier) {
    val data = snapshot.value
    val context = LocalContext.current
    var query by rememberSaveable { mutableStateOf("") }
    var kind by rememberSaveable { mutableStateOf<String?>(null) }
    var program by rememberSaveable { mutableStateOf<String?>(null) }

    val texts = remember(data) { data.rows.map(Budget::searchText) }
    val shown by produceState(data.rows.withIndex().toList(), data, query, kind, program) {
        value = withContext(Dispatchers.Default) { Budget.filter(data.rows, texts, kind, program, query) }
    }
    val asOf = remember(data.builtAt) { asOfDate(data.builtAt) }

    LazyColumn(modifier.fillMaxSize().background(Paper)) {
        item(key = "status") { SpecialStatusNote(snapshot.status, snapshot.fetchedAt, asOf = asOf) }
        item(key = "poster") { Poster(data, onCsv = { context.openUrl(Budget.CHANGES_CSV) }) }
        item(key = "filters") {
            Filters(data, query, { query = it }, kind, { kind = it }, program, { program = it }, shown.size)
        }
        items(shown, key = { it.value.p + ":" + it.value.i + ":" + it.index }) { (index, row) ->
            ChangeItem(index + 1, row) { if (row.x.isNotEmpty()) context.openUrl(Budget.SITE + row.x) }
        }
        if (shown.isEmpty()) {
            item(key = "empty") {
                Text(
                    stringResource(R.string.budget_changes_none),
                    Modifier.fillMaxWidth().padding(24.dp),
                    color = Grey,
                    textAlign = TextAlign.Center,
                )
            }
        }
        item(key = "foot") { Footer(asOf, open = { context.openUrl(Budget.SITE + it) }) }
    }
}

@Composable
private fun Poster(data: Budget.ChangesList, onCsv: () -> Unit) {
    val wall = remember(data) {
        data.rows.take(160).withIndex().joinToString(" ■ ") { (i, r) ->
            "${i + 1} ${r.k.uppercase()} ${r.h?.let(Budget::peso).orEmpty()} ${r.t}"
        }
    }
    Box(Modifier.fillMaxWidth().clipToBounds()) {
        // The faint wall of the first projects, and the red fist printed over it.
        Text(
            wall,
            Modifier.matchParentSize().padding(6.dp),
            fontFamily = JetBrainsMono,
            fontSize = 7.sp,
            lineHeight = 9.sp,
            color = Ink.copy(alpha = 0.18f),
            overflow = androidx.compose.ui.text.style.TextOverflow.Clip,
        )
        Image(
            painterResource(R.drawable.budget_campaign_fist),
            contentDescription = null,
            modifier = Modifier.matchParentSize().alpha(0.85f),
            alignment = Alignment.BottomEnd,
            contentScale = ContentScale.FillHeight,
        )
        Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 20.dp)) {
            Image(
                painterResource(R.drawable.bettergov_wordmark),
                contentDescription = "BetterGov.PH",
                modifier = Modifier.background(Paper).padding(horizontal = 6.dp, vertical = 4.dp).height(22.dp),
            )
            Spacer(Modifier.height(14.dp))
            Column(Modifier.semantics { heading() }) {
                listOf("WE ARE" to Ink, "NOT" to Red, "IGNORANT" to Ink).forEach { (word, color) ->
                    Text(
                        word,
                        Modifier.background(Paper).padding(horizontal = 4.dp),
                        fontFamily = Anton,
                        fontSize = 64.sp,
                        lineHeight = 58.sp,
                        color = color,
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            Text(
                stringResource(R.string.budget_changes_sub, "%,d".format(Locale.US, data.totals.records)),
                Modifier.background(Paper).padding(horizontal = 8.dp, vertical = 4.dp),
                fontFamily = Inter,
                fontWeight = FontWeight.SemiBold,
                fontSize = 19.sp,
                lineHeight = 23.sp,
                color = Ink,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(R.string.budget_changes_count) + " " + Budget.DEO_MEANING,
                Modifier.background(Paper).padding(horizontal = 8.dp, vertical = 2.dp),
                fontFamily = Inter,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                color = Ink,
            )
            Spacer(Modifier.height(12.dp))
            Text(
                stringResource(R.string.budget_changes_csv).uppercase(),
                Modifier.minimumInteractiveComponentSize().background(Ink).clickable(onClick = onCsv).padding(horizontal = 14.dp, vertical = 9.dp),
                fontFamily = JetBrainsMono,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                letterSpacing = 0.7.sp,
                color = Paper,
            )
        }
    }
    Box(Modifier.fillMaxWidth().height(3.dp).background(Ink))
}

@Composable
private fun Filters(
    data: Budget.ChangesList,
    query: String,
    onQuery: (String) -> Unit,
    kind: String?,
    onKind: (String?) -> Unit,
    program: String?,
    onProgram: (String?) -> Unit,
    shown: Int,
) {
    val counts = remember(data) { data.rows.groupingBy { it.k }.eachCount() }
    Column(Modifier.fillMaxWidth().padding(top = 6.dp)) {
        SearchField(query, onQuery, stringResource(R.string.budget_changes_search))
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Tag(stringResource(R.string.budget_all), kind == null) { onKind(null) }
            Budget.KINDS.forEach { k ->
                Tag("$k ${"%,d".format(Locale.US, counts[k] ?: 0)}", kind == k, red = k == Budget.KIND_INSERTED) { onKind(k) }
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Tag(stringResource(R.string.budget_all_programs), program == null) { onProgram(null) }
            Budget.PROGRAM_LABELS.forEach { (key, label) -> Tag(label, program == key) { onProgram(key) } }
        }
        Text(
            stringResource(R.string.budget_changes_shown, "%,d".format(Locale.US, shown)),
            Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            fontFamily = JetBrainsMono,
            fontSize = 11.sp,
            color = Grey,
        )
    }
}

/** A filter as a square tag, like the page's INSERTED labels: solid when chosen. */
@Composable
private fun Tag(text: String, selected: Boolean, red: Boolean = false, onClick: () -> Unit) {
    val solid = if (red) Red else Ink
    Text(
        text.uppercase(),
        Modifier
            .minimumInteractiveComponentSize()
            .then(if (selected) Modifier.background(solid) else Modifier.border(1.dp, solid))
            .selectable(selected = selected, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 5.dp),
        fontFamily = JetBrainsMono,
        fontWeight = FontWeight.Bold,
        fontSize = 11.sp,
        letterSpacing = 0.5.sp,
        color = if (selected) Color.White else solid,
    )
}

@Composable
private fun ChangeItem(number: Int, r: Budget.ChangeRow, onClick: () -> Unit) {
    val meta = remember(r) { Budget.meta(r) }
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 6.dp).height(IntrinsicSize.Min)) {
        // Insertions shout: a red edge; changed amounts get a faint one.
        Box(Modifier.width(if (r.inserted) 3.dp else 2.dp).fillMaxHeight().background(if (r.inserted) Red else Ink.copy(alpha = 0.18f)))
        Column(Modifier.padding(start = 8.dp)) {
            Text(
                buildAnnotatedString {
                    withStyle(SpanStyle(color = Faint, fontSize = 10.sp)) { append("%,d".format(Locale.US, number)) }
                    append("  ")
                    val tagStyle = if (r.inserted) {
                        SpanStyle(background = Red, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    } else {
                        SpanStyle(color = Ink, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    }
                    withStyle(tagStyle) { append(if (r.inserted) " ${r.k.uppercase()} " else "[${r.k.uppercase()}]") }
                    append("  ")
                    if (r.inserted) {
                        withStyle(SpanStyle(color = RedDeep, fontWeight = FontWeight.Bold)) { append(r.h?.let(Budget::peso) ?: "") }
                        r.m?.let { withStyle(SpanStyle(color = Grey, fontSize = 11.sp)) { append(" · listed as $it lines") } }
                    } else {
                        withStyle(SpanStyle(color = Ink, fontWeight = FontWeight.Bold)) {
                            append(r.n?.let(Budget::peso) ?: "none")
                            append(" → ")
                            append(r.h?.let(Budget::peso) ?: "none")
                        }
                        r.d?.let {
                            withStyle(SpanStyle(color = if (r.k == Budget.KIND_INCREASED) Green else RedDeep)) {
                                append(" (${Budget.signedPeso(it)})")
                            }
                        }
                    }
                },
                fontFamily = JetBrainsMono,
                fontSize = 12.sp,
                lineHeight = 17.sp,
            )
            if (r.unconfirmed) {
                Text(
                    stringResource(R.string.budget_unconfirmed),
                    Modifier.padding(top = 2.dp).border(1.dp, Grey).padding(horizontal = 4.dp),
                    fontFamily = Inter,
                    fontSize = 10.sp,
                    color = Grey,
                )
            }
            Text(r.t, Modifier.padding(top = 2.dp), fontFamily = Inter, fontSize = 14.sp, lineHeight = 19.sp, color = Ink)
            Text(
                buildAnnotatedString {
                    append(meta.lead)
                    meta.badge?.let {
                        append(" ")
                        withStyle(SpanStyle(fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold, color = Ink, fontSize = 10.sp)) {
                            append("[$it]")
                        }
                    }
                    meta.reps?.let {
                        append(" · ")
                        withStyle(SpanStyle(color = Ink, fontWeight = FontWeight.SemiBold)) { append(it) }
                    }
                },
                Modifier.padding(top = 1.dp),
                fontFamily = Inter,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                color = Grey,
            )
        }
    }
}

@Composable
private fun Footer(asOf: String?, open: (String) -> Unit) {
    val text = Color(0xFFF3EEE4).copy(alpha = 0.82f)
    Column(
        Modifier.fillMaxWidth().padding(top = 20.dp).background(Ink).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            "budget.bettergov.ph/hgab/2027/we-are-not-ignorant",
            fontFamily = JetBrainsMono,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            color = Color.White,
            modifier = Modifier.minimumInteractiveComponentSize().clickable { open("/hgab/2027/we-are-not-ignorant") },
        )
        Text(
            Budget.CHANGES_FOOTNOTE + (asOf?.let { " As of $it." } ?: ""),
            fontFamily = Inter,
            fontSize = 12.sp,
            lineHeight = 17.sp,
            color = text,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            FootLink(stringResource(R.string.budget_disclaimers)) { open("/hgab/2027/methodology#disclaimer") }
            FootLink(stringResource(R.string.budget_deo_restrictions)) { open("/hgab/2027/methodology#deo-mapping-restrictions") }
            FootLink(stringResource(R.string.budget_sources)) { open("/hgab/2027/sources") }
        }
        Text(stringResource(R.string.budget_credit), fontFamily = Inter, fontSize = 11.sp, color = text)
    }
}

@Composable
private fun FootLink(label: String, onClick: () -> Unit) {
    Text(
        label,
        Modifier.minimumInteractiveComponentSize().wrapContentWidth().clickable(onClick = onClick).padding(vertical = 4.dp),
        fontFamily = Inter,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        color = Color.White,
    )
}

/** The list's build date in Manila, "October 27, 2026"; null when unreadable. */
private fun asOfDate(builtAt: String?): String? = builtAt?.let {
    runCatching {
        OffsetDateTime.parse(it).atZoneSameInstant(ZoneId.of("Asia/Manila"))
            .format(DateTimeFormatter.ofPattern("MMMM d, yyyy", Locale.US))
    }.getOrNull()
}
