package io.github.redelpedron.bettergovlite.ui.common

import androidx.annotation.DrawableRes
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.unit.Dp
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.redelpedron.bettergovlite.R
import io.github.redelpedron.bettergovlite.ui.theme.EdNavy
import io.github.redelpedron.bettergovlite.ui.theme.LocalEd
import io.github.redelpedron.bettergovlite.ui.theme.HeroSubtitle

/*
 * The app's page layout, after bettergov.ph: a blue hero band on top (title,
 * subtitle, search, filters, translucent cards) over white sections. Screens
 * use these pieces rather than styling their own, so the look stays in one
 * place.
 */

/** True inside a [HeroBand]: [SearchField] and [Pill] switch to their on-blue look. */
val LocalOnHero = staticCompositionLocalOf { false }

/**
 * Search boxes on the band: white in Light, as on bettergov.ph; in Dark a
 * raised navy with a light edge, so the box stands out from the band.
 */
val HeroFieldColor: Color @Composable get() = if (LocalEd.current.isDark) LocalEd.current.paper3 else MaterialTheme.colorScheme.surface

@Composable
fun Modifier.heroFieldEdge(shape: androidx.compose.ui.graphics.Shape): Modifier =
    if (LocalEd.current.isDark) border(1.dp, Color.White.copy(alpha = 0.28f), shape) else this

/** Translucent white for cards and pills on the blue band. */
val HeroGlass = Color.White.copy(alpha = 0.10f)
private val HeroGlassBorder = Color.White.copy(alpha = 0.22f)

/**
 * The blue band at the top of a screen. [title] and [subtitle] are optional;
 * [content] (search, pills, glass cards) is laid out below them.
 */
@Composable
fun HeroBand(
    title: String? = null,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
    offline: Boolean = false,
    content: @Composable ColumnScope.() -> Unit = {},
) {
    CompositionLocalProvider(LocalOnHero provides true) {
        Column(
            modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(LocalEd.current.bandTop, LocalEd.current.bandBottom))).padding(contentPadding),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (title != null) Text(title, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge, color = Color.White)
            if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = HeroSubtitle)
            if (offline) OfflineTag()
            content()
        }
    }
}

/**
 * A screen: the [HeroBand] as the first row of one scrolling list, then
 * [content] on white. The band always scrolls away with the page (no screen
 * pins it), so every screen behaves the same; see docs/DESIGN.md.
 */
@Composable
fun HeroList(
    title: String? = null,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    state: LazyListState = rememberLazyListState(),
    offline: Boolean = false,
    hero: @Composable ColumnScope.() -> Unit = {},
    content: LazyListScope.() -> Unit,
) {
    LazyColumn(
        modifier.fillMaxSize(),
        state = state,
        contentPadding = PaddingValues(bottom = 12.dp),
    ) {
        // No gap under the band: a first blue strip sits right against it on
        // every page. Rows that want air (cards) pad themselves.
        item(key = "__hero__", contentType = "hero") { HeroBand(title, subtitle, offline = offline, content = hero) }
        content()
    }
}

/**
 * Loading and failure as list rows under the band, so a page keeps its band
 * while it waits or fails instead of swapping to a bare spinner.
 */
fun LazyListScope.loadingRow(key: String = "__loading__", compact: Boolean = false) =
    item(key = key, contentType = "state") { LoadingBox(Modifier.height(if (compact) 120.dp else 200.dp)) }

// Error rows have a minimum height, not a fixed one, so large text grows them instead of clipping.

/**
 * A failure under the band, with Retry. [compact] for one part of a page
 * (search results under a page that did load); give each row its own [key]
 * when a page has more than one.
 */
fun LazyListScope.errorRow(
    error: io.github.redelpedron.bettergovlite.data.ApiError,
    retry: () -> Unit,
    key: String = "__error__",
    compact: Boolean = false,
) = item(key = key, contentType = "state") { ErrorBox(error, retry, Modifier.heightIn(min = if (compact) 200.dp else 260.dp)) }

/** A page's band over its spinner or error while the page itself is not ready yet. */
@Composable
fun HeroPending(
    state: UiState<*>,
    retry: () -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    subtitle: String? = null,
) {
    HeroList(title, subtitle, modifier) {
        if (state is UiState.Failure) errorRow(state.error, retry) else loadingRow()
    }
}

/** "Works offline", one small tag on the band of pages whose data is built into the app. */
@Composable
private fun OfflineTag() {
    Text(
        stringResource(R.string.offline_tag).uppercase(),
        Modifier.background(HeroGlass, MaterialTheme.shapes.extraSmall)
            .border(1.dp, HeroGlassBorder, MaterialTheme.shapes.extraSmall)
            .padding(horizontal = 6.dp, vertical = 2.dp),
        style = MaterialTheme.typography.labelSmall,
        color = Color.White,
    )
}

/** A white search box on the band that opens search elsewhere when tapped. */
@Composable
fun HeroSearchButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.small,
        color = HeroFieldColor,
        modifier = modifier.fillMaxWidth().heightIn(min = 48.dp).heroFieldEdge(MaterialTheme.shapes.small),
    ) {
        Row(Modifier.padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(painterResource(R.drawable.ic_search), null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.width(8.dp))
            Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** A row of [Pill]s that scrolls sideways. */
@Composable
fun PillRow(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    Row(modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp), content = content)
}

/**
 * A filter or quick action. On the blue band: a glass pill, solid white when
 * [selected]. Elsewhere: an outlined pill, solid navy when selected.
 */
@Composable
fun Pill(text: String, selected: Boolean = false, @DrawableRes icon: Int? = null, onClick: () -> Unit) {
    val onHero = LocalOnHero.current
    val container = when {
        onHero && selected -> Color.White
        onHero -> HeroGlass
        selected -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.surface
    }
    val content = when {
        // The band's own blue: dark enough on white in both themes.
        onHero && selected -> LocalEd.current.bandTop
        onHero -> Color.White
        selected -> MaterialTheme.colorScheme.onPrimary
        else -> MaterialTheme.colorScheme.onSurface
    }
    val border = when {
        selected -> null
        onHero -> BorderStroke(1.dp, HeroGlassBorder)
        else -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    }
    // A selectable Surface tells TalkBack which filter is on; it also keeps the 48dp touch target.
    Surface(selected = selected, onClick = onClick, shape = MaterialTheme.shapes.large, color = container, contentColor = content, border = border) {
        Row(
            Modifier.padding(start = if (icon != null) 10.dp else 12.dp, end = 12.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (icon != null) Icon(painterResource(icon), contentDescription = null, Modifier.size(16.dp))
            Text(text, style = MaterialTheme.typography.labelLarge, maxLines = 1)
        }
    }
}

/** A translucent card on the blue band, like the Popular services panel. */
@Composable
fun GlassCard(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    val inner: @Composable () -> Unit = { Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp), content = content) }
    if (onClick != null) {
        Surface(onClick = onClick, modifier = modifier, shape = MaterialTheme.shapes.large, color = HeroGlass, contentColor = Color.White) { inner() }
    } else {
        Surface(modifier = modifier, shape = MaterialTheme.shapes.large, color = HeroGlass, contentColor = Color.White) { inner() }
    }
}

/** A small figure on the band: a big number over its label. */
@Composable
fun HeroStat(value: String, label: String, modifier: Modifier = Modifier) {
    GlassCard(modifier.semantics(mergeDescendants = true) {}) {
        Text(value, style = MaterialTheme.typography.titleLarge, maxLines = 1)
        Text(label, style = MaterialTheme.typography.labelMedium, color = HeroSubtitle, maxLines = 2)
    }
}

/**
 * A section's title as a blue strip with white capitals, the same blue as the
 * band, so the band's color carries down the page. Lists use it between their
 * parts; [SectionCard] uses it as its top. [action] is a "see all" link.
 */
@Composable
fun SectionHeader(
    text: String,
    modifier: Modifier = Modifier,
    action: String? = null,
    onAction: (() -> Unit)? = null,
    alert: Boolean = false,
) {
    Row(
        // At least 36dp, growing with large text instead of clipping it; a heading for TalkBack.
        modifier.fillMaxWidth().background(if (alert) LocalEd.current.stripAlert else LocalEd.current.strip).padding(start = 16.dp, end = 8.dp)
            .heightIn(min = 36.dp).semantics { heading() },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text.uppercase(),
            Modifier.weight(1f),
            style = MaterialTheme.typography.labelMedium,
            color = Color.White,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (action != null && onAction != null) {
            TextWithIcon(
                action,
                LinkKind.Inside,
                MaterialTheme.typography.labelMedium,
                Modifier.minimumInteractiveComponentSize().clickable(onClick = onAction).padding(vertical = 6.dp, horizontal = 8.dp),
                Color.White,
            )
        }
    }
}

/** A white section card under the band, topped by a blue [SectionHeader], with an optional "see all" link. */
@Composable
fun SectionCard(
    title: String?,
    modifier: Modifier = Modifier,
    seeAll: String? = null,
    onSeeAll: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    OutlinedCard(
        modifier.fillMaxWidth().padding(horizontal = 12.dp),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
    ) {
        if (title != null || seeAll != null) {
            SectionHeader(title.orEmpty(), Modifier, seeAll, onSeeAll)
        }
        Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            content()
        }
    }
}

/**
 * One item in a list of cards (a project, a city): white, a hairline edge, no
 * strip. Sections use [SectionCard]; these are the only two card styles.
 */
@Composable
fun ListCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    OutlinedCard(
        modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
        content = content,
    )
}
