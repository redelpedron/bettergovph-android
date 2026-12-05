package io.github.redelpedron.bettergovlite.ui.news

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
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

/** bettergov.ph/news: the e.gov.ph feed, by category, with articles read in the app. */
@Composable
fun NewsScreen(vm: NewsViewModel, modifier: Modifier = Modifier, startArticle: Int? = null) {
    var openId by rememberSaveable { mutableStateOf(startArticle) }
    val id = openId
    if (id != null) {
        BackHandler { openId = null }
        NewsArticle(id, vm, modifier)
        return
    }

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
    HeroList(
        subtitle = stringResource(R.string.news_hero_subtitle),
        modifier = modifier,
        state = listState,
        hero = {
            PillRow {
                Pill(stringResource(R.string.news_all), state.categoryId == null) { vm.select(null) }
                News.categories.forEach { c -> Pill(c.label, state.categoryId == c.id) { vm.select(c.id) } }
            }
        },
    ) {
        when {
            state.items.isEmpty() && error != null -> item { ErrorBox(error, vm::retry, Modifier.height(240.dp)) }
            state.items.isEmpty() -> item { LoadingBox(Modifier.height(160.dp)) }
            else -> {
                item(key = "__section__") {
                    SectionHeader(state.categoryId?.let { News.category(it).label } ?: stringResource(R.string.news_latest))
                }
                items(state.items, key = { it.id }) { item ->
                    NewsRow(item) { openId = item.id }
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
).joinToString("  ·  ")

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
            val body = remember(s.data, linkColor) {
                AnnotatedString.fromHtml(
                    s.data.html,
                    linkStyles = TextLinkStyles(SpanStyle(color = linkColor, textDecoration = TextDecoration.Underline)),
                    // Links in the article go through the same checks as every other link.
                    linkInteractionListener = { link -> (link as? LinkAnnotation.Url)?.let { context.openUrl(it.url) } },
                )
            }
            HeroList(
                article.title,
                meta(article) + if (minutes > 0) "  ·  " + stringResource(R.string.news_minutes, minutes) else "",
                modifier,
            ) {
                item {
                    Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(body, style = MaterialTheme.typography.bodyLarge)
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
