package io.github.redelpedron.bettergovlite.ui.news

import io.github.redelpedron.bettergovlite.ui.common.LinkKind
import io.github.redelpedron.bettergovlite.ui.common.TextWithIcon
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.clickable
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.fromHtml
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.redelpedron.bettergovlite.R
import io.github.redelpedron.bettergovlite.data.News
import io.github.redelpedron.bettergovlite.ui.common.SectionHeader
import io.github.redelpedron.bettergovlite.ui.common.ErrorBox
import io.github.redelpedron.bettergovlite.ui.common.LoadingBox
import io.github.redelpedron.bettergovlite.ui.common.HeroPending
import io.github.redelpedron.bettergovlite.ui.common.UiState
import io.github.redelpedron.bettergovlite.ui.common.openUrl
import io.github.redelpedron.bettergovlite.ui.common.HeroList
import io.github.redelpedron.bettergovlite.ui.common.Pill
import io.github.redelpedron.bettergovlite.ui.common.PillRow
import io.github.redelpedron.bettergovlite.ui.common.SubPageBack
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import io.github.redelpedron.bettergovlite.ui.common.loadingRow
import io.github.redelpedron.bettergovlite.ui.common.errorRow
import io.github.redelpedron.bettergovlite.ui.common.Refreshable
import io.github.redelpedron.bettergovlite.ui.common.FreshnessNote

/** bettergov.ph/news: the e.gov.ph feed, by category, with articles read in the app. */
@Composable
fun NewsScreen(vm: NewsViewModel, modifier: Modifier = Modifier, startArticle: Int? = null, onExit: () -> Unit = {}) {
    var openId by rememberSaveable { mutableStateOf(startArticle) }
    val id = openId
    val pages = rememberSaveableStateHolder()
    if (id != null) {
        // An article opened straight from Home goes back to Home, not to the list.
        SubPageBack { if (id == startArticle) onExit() else openId = null }
        pages.SaveableStateProvider("article-$id") { NewsArticle(id, vm, modifier) }
        return
    }
    pages.SaveableStateProvider("list") { NewsList(vm, modifier) { openId = it } }
}

@Composable
private fun NewsList(vm: NewsViewModel, modifier: Modifier, open: (Int) -> Unit) {

    val state by vm.state.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    val nearEnd by remember {
        derivedStateOf {
            val last = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            last >= listState.layoutInfo.totalItemsCount - 3
        }
    }
    LaunchedEffect(nearEnd, state.canLoadMore) { if (nearEnd && state.canLoadMore) vm.loadMore() }

    val error = state.error
    Refreshable(state.refreshing, vm::refresh, modifier) {
    HeroList(
        subtitle = stringResource(R.string.news_hero_subtitle),
        state = listState,
        hero = {
            PillRow {
                Pill(stringResource(R.string.news_all), state.categoryId == null) { vm.select(null) }
                News.categories.forEach { c -> Pill(c.label, state.categoryId == c.id) { vm.select(c.id) } }
            }
        },
    ) {
        when {
            state.items.isEmpty() && error != null -> errorRow(error, vm::retry)
            state.items.isEmpty() -> loadingRow()
            else -> {
                item(key = "__section__") {
                    SectionHeader(state.categoryId?.let { News.category(it).label } ?: stringResource(R.string.news_latest))
                }
                state.kept?.let { k -> item(key = "__kept__") { FreshnessNote(k.status, k.fetchedAt) } }
                item(key = "__gazette__") { GazetteLink() }
                items(state.items, key = { it.id }) { item ->
                    NewsRow(item) { open(item.id) }
                    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                }
                item {
                    Box(Modifier.fillMaxWidth().padding(12.dp), contentAlignment = Alignment.Center) {
                        when {
                            state.loading -> CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
                            error != null -> TextButton(onClick = vm::retry) { Text(stringResource(R.string.retry)) }
                        }
                    }
                    NewsCredit()
                }
            }
        }
    }
    }
}

@Composable
private fun NewsRow(item: News.Item, onClick: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            meta(item),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(item.title, style = MaterialTheme.typography.titleSmall, maxLines = 3, overflow = TextOverflow.Ellipsis)
    }
}

private fun meta(item: News.Item): String = listOfNotNull(
    News.category(item.categoryId).label.uppercase(),
    item.date?.format(News.dateFormat),
    item.source,
).joinToString(" · ")

@Composable
private fun NewsArticle(id: Int, vm: NewsViewModel, modifier: Modifier) {
    val context = LocalContext.current
    LaunchedEffect(id) { vm.openArticle(id) }
    val open by vm.article.collectAsStateWithLifecycle()
    // Until the view model switches over, it may still hold the last article.
    val state = open?.takeIf { it.id == id }?.state ?: UiState.Loading
    when (val s = state) {
        UiState.Idle, UiState.Loading, is UiState.Failure -> HeroPending(s, vm::retryArticle, modifier)
        is UiState.Success -> {
            val article = s.data.item
            val minutes = s.data.minutes
            val linkColor = MaterialTheme.colorScheme.primary
            // Each block keeps its own inline HTML (bold, italics, links); the
            // screen gives blocks their spacing, which Compose's HTML reader drops.
            val blocks = remember(s.data, linkColor) {
                News.blocks(s.data.html).map { block ->
                    block to AnnotatedString.fromHtml(
                        block.html,
                        linkStyles = TextLinkStyles(SpanStyle(color = linkColor, textDecoration = TextDecoration.Underline)),
                        // Links in the article go through the same checks as every other link.
                        linkInteractionListener = { link -> (link as? LinkAnnotation.Url)?.let { context.openUrl(it.url) } },
                    )
                }
            }
            HeroList(
                article.title,
                meta(article) + if (minutes > 0) " · " + stringResource(R.string.news_minutes, minutes) else "",
                modifier,
            ) {
                item { Spacer(Modifier.height(10.dp)) }
                itemsIndexed(blocks) { i, (block, text) -> ArticleBlock(block, text, lede = i == 0) }
                item {
                    Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOfNotNull(article.videoUrl, article.redirectUrl).distinct().forEach { url ->
                            TextButton(onClick = { context.openUrl(url) }) {
                                Text(url.removePrefix("https://").removePrefix("http://"), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        NewsCredit()
                    }
                }
            }
        }
    }
}

/** One block of an article: paragraph, heading, quote, list item or rule. */
@Composable
private fun ArticleBlock(block: News.Block, text: AnnotatedString, lede: Boolean) {
    val reading = MaterialTheme.typography.bodyLarge.copy(lineHeight = 26.sp)
    when (block.kind) {
        News.Block.Kind.Paragraph -> Text(
            text,
            Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            // The first paragraph is the lede, set a little stronger, as news sites do.
            style = if (lede) reading.copy(fontSize = 18.sp, lineHeight = 28.sp, fontWeight = FontWeight.Medium) else reading,
        )
        News.Block.Kind.Heading -> Text(
            text,
            Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
        )
        News.Block.Kind.Quote -> Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp).height(IntrinsicSize.Min)) {
            Box(Modifier.width(3.dp).fillMaxHeight().background(MaterialTheme.colorScheme.primary))
            Text(
                text,
                Modifier.padding(start = 12.dp),
                style = reading.copy(fontStyle = FontStyle.Italic),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        News.Block.Kind.Bullet, News.Block.Kind.Numbered -> Row(Modifier.padding(start = 20.dp, end = 16.dp, top = 3.dp, bottom = 3.dp)) {
            Text(
                if (block.kind == News.Block.Kind.Bullet) "•" else "${block.number}.",
                Modifier.width(24.dp),
                style = reading,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(text, style = reading)
        }
        News.Block.Kind.Rule -> HorizontalDivider(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), color = MaterialTheme.colorScheme.outlineVariant)
    }
}

/**
 * bettergov.ph lists the Official Gazette beside the Philippine News Agency
 * under Resources; the app links it here, above the news it sits with.
 */
@Composable
private fun GazetteLink() {
    val context = LocalContext.current
    Column(
        Modifier.fillMaxWidth().clickable { context.openUrl(GAZETTE) }.padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        TextWithIcon(stringResource(R.string.news_gazette), LinkKind.External, MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
        Text(stringResource(R.string.news_gazette_sub), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
}

private const val GAZETTE = "https://www.officialgazette.gov.ph"

/** News is e.gov.ph's content, not BetterGov.ph's, so it gets its own credit line. */
@Composable
private fun NewsCredit() {
    Text(
        stringResource(R.string.news_source),
        Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}
