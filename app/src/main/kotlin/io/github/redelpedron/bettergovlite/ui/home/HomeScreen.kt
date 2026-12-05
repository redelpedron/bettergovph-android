package io.github.redelpedron.bettergovlite.ui.home

import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.annotation.DrawableRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.AssistChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.redelpedron.bettergovlite.R
import io.github.redelpedron.bettergovlite.ui.common.GlassCard
import io.github.redelpedron.bettergovlite.ui.common.HeroBand
import io.github.redelpedron.bettergovlite.ui.common.HeroGlass
import io.github.redelpedron.bettergovlite.ui.common.HeroSearchButton
import io.github.redelpedron.bettergovlite.ui.common.Pill
import io.github.redelpedron.bettergovlite.ui.common.SectionCard
import io.github.redelpedron.bettergovlite.ui.theme.HeroIconCircle
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import io.github.redelpedron.bettergovlite.data.Budget
import io.github.redelpedron.bettergovlite.data.DatedHoliday
import io.github.redelpedron.bettergovlite.data.Guide
import io.github.redelpedron.bettergovlite.data.HolidayFile
import io.github.redelpedron.bettergovlite.data.Trending
import io.github.redelpedron.bettergovlite.data.upcoming
import io.github.redelpedron.bettergovlite.ui.guides.GuideDetail
import io.github.redelpedron.bettergovlite.data.Flood
import io.github.redelpedron.bettergovlite.data.Holidays
import io.github.redelpedron.bettergovlite.data.Hotlines
import io.github.redelpedron.bettergovlite.data.News
import io.github.redelpedron.bettergovlite.data.ServiceCategory
import io.github.redelpedron.bettergovlite.ui.common.LoaderViewModel
import io.github.redelpedron.bettergovlite.ui.common.UiState
import io.github.redelpedron.bettergovlite.ui.common.openUrl
import io.github.redelpedron.bettergovlite.ui.common.rememberOffline
import io.github.redelpedron.bettergovlite.ui.news.NewsViewModel
import io.github.redelpedron.bettergovlite.ui.projects.pesosShort
import java.text.NumberFormat
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
import io.github.redelpedron.bettergovlite.ui.common.SubPageBack
import androidx.compose.runtime.saveable.rememberSaveableStateHolder

/** Where Home's previews lead. */
interface HomeNav {
    fun search()
    fun searchFor(query: String)
    fun hotlines()
    fun holidays()
    fun news(articleId: Int?)
    fun services(category: String?)
    fun projects()
    fun government()
    fun philippines()
    fun travel()
    fun transparency()
    fun budget()
    fun more()
    fun charts()
}

/** What Home shows from the bundled files. */
private class Bundled(
    val emergency: List<Hotlines.Entry>,
    val hotlineCount: Int,
    val upcoming: List<DatedHoliday>,
    val holidays: HolidayFile,
    val summary: Flood.Summary,
    val trending: Trending.Data,
    val guides: List<Guide>,
)

/**
 * The start screen: a few items from each section, each leading to the
 * full section. Hotlines, the next holiday and project totals are bundled,
 * so Home is useful offline; news and services fill in when online.
 */
@Composable
fun HomeScreen(
    news: NewsViewModel,
    categories: LoaderViewModel<List<ServiceCategory>>,
    budget: LoaderViewModel<List<Budget.GaaYearTotal>>,
    nav: HomeNav,
    modifier: Modifier = Modifier,
) {
    val today = remember { LocalDate.now(ZoneId.of("Asia/Manila")) }
    // Bundled sections appear once read; the rest of Home doesn't wait for them.
    val bundled = rememberOffline {
        val all = hotlines()
        val file = holidays()
        Bundled(
            Hotlines.essentials(all), all.size, Holidays.upcoming(file, today, 4), file,
            floodSummary(), trending(), guides(),
        )
    }.let { (it as? UiState.Success)?.data }
    // The directory is the largest file, so its count fills in on its own.
    val officeCount = (rememberOffline { directory().sumOf { it.records.size } } as? UiState.Success)?.data

    // A trending item with a bundled guide opens it right here.
    var guideId by rememberSaveable { mutableStateOf<String?>(null) }
    val guide = bundled?.guides?.firstOrNull { it.id == guideId }
    val pages = rememberSaveableStateHolder()
    if (guide != null) {
        SubPageBack { guideId = null }
        pages.SaveableStateProvider("guide-" + guide.id) { GuideDetail(guide, modifier = modifier) }
        return
    }
    pages.SaveableStateProvider("home") { HomeList(bundled, officeCount, news, categories, budget, nav, modifier, openGuide = { guideId = it }) }
}

@Composable
private fun HomeList(
    bundled: Bundled?,
    officeCount: Int?,
    news: NewsViewModel,
    categories: LoaderViewModel<List<ServiceCategory>>,
    budget: LoaderViewModel<List<Budget.GaaYearTotal>>,
    nav: HomeNav,
    modifier: Modifier,
    openGuide: (String) -> Unit,
) {
    val context = LocalContext.current
    val newsState by news.state.collectAsStateWithLifecycle()
    val categoryState by categories.state.collectAsStateWithLifecycle()
    val budgetState by budget.state.collectAsStateWithLifecycle()
    val servicesCount = (categoryState as? UiState.Success)?.data?.sumOf { it.count }?.takeIf { it > 0 }

    LazyColumn(
        modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { Hero(nav) }

        if (bundled != null) item(key = "trending") {
            MostRequested(bundled.trending, servicesCount, openGuide = openGuide, openServices = { nav.services(null) })
        }

        if (bundled != null) item {
            SectionCard(stringResource(R.string.home_emergency), seeAll = stringResource(R.string.home_all_hotlines), onSeeAll = nav::hotlines) {
                bundled.emergency.forEach { e ->
                    val number = e.hotline.numbers.firstOrNull()
                    val action = number?.let(Hotlines::action)
                    Row(
                        Modifier.fillMaxWidth()
                            .clickable(enabled = action != null) { action?.let { context.openUrl(it.uri) } }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(e.hotline.name, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            number?.let {
                                Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        if (action != null) {
                            Icon(
                                painterResource(if (action.isText) R.drawable.ic_sms else R.drawable.ic_call),
                                contentDescription = stringResource(R.string.home_call, e.hotline.name),
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }
        }

        if (bundled != null && bundled.upcoming.isNotEmpty()) item(key = "holidays") {
            val year = bundled.upcoming.first().date.year
            val inYear = bundled.holidays.years.firstOrNull { it.year == year }?.holidays.orEmpty().count(Holidays::isDayOff)
            UpcomingHolidays(bundled.upcoming, bundled.holidays.typeLabels, inYear, year, nav::holidays)
        }

        item {
            SectionCard(stringResource(R.string.home_news), seeAll = stringResource(R.string.home_all_news), onSeeAll = { nav.news(null) }) {
                val items = newsState.items.take(3)
                when {
                    items.isNotEmpty() -> items.forEachIndexed { i, n ->
                        if (i > 0) HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                        Column(Modifier.fillMaxWidth().clickable { nav.news(n.id) }.padding(vertical = 6.dp)) {
                            Text(
                                listOfNotNull(News.category(n.categoryId).label.uppercase(), n.date?.format(News.dateFormat))
                                    .joinToString("  ·  "),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(n.title, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    newsState.error != null -> Quiet(stringResource(R.string.home_offline))
                    else -> Quiet(stringResource(R.string.home_loading))
                }
            }
        }

        item {
            SectionCard(stringResource(R.string.home_services), seeAll = stringResource(R.string.home_all_services), onSeeAll = { nav.services(null) }) {
                when (val s = categoryState) {
                    is UiState.Success -> CategoryChips(s.data.sortedByDescending { it.count }.take(8)) { nav.services(it) }
                    is UiState.Failure -> Quiet(stringResource(R.string.home_services_offline))
                    else -> Quiet(stringResource(R.string.home_loading))
                }
            }
        }

        if (bundled != null) item(key = "overview") {
            val whole = NumberFormat.getIntegerInstance(Locale.US)
            val summary = bundled.summary
            val gaa = (budgetState as? UiState.Success)?.data?.maxByOrNull { it.year }?.takeIf { it.amount > 0 }
            val figures = listOfNotNull(
                servicesCount?.let { Figure(whole.format(it), stringResource(R.string.home_fig_services), { nav.services(null) }) },
                Figure(whole.format(bundled.guides.size), stringResource(R.string.home_fig_guides), { nav.services(null) }),
                gaa?.let { Figure(Budget.shortPeso(it.amount), stringResource(R.string.home_fig_budget, it.year), nav::budget) },
                Figure(whole.format(summary.totalProjects), stringResource(R.string.home_fig_projects), nav::projects),
                Figure(pesosShort(summary.totalCost), stringResource(R.string.home_fig_project_cost), nav::projects),
                Figure(whole.format(summary.uniqueContractors), stringResource(R.string.projects_stat_contractors), nav::projects),
                Figure(whole.format(bundled.hotlineCount), stringResource(R.string.home_fig_hotlines), nav::hotlines),
                officeCount?.let { Figure(whole.format(it), stringResource(R.string.home_fig_offices), nav::government) },
            )
            Overview(figures, stringResource(R.string.home_overview_note))
        }

        item {
            SectionCard(stringResource(R.string.home_explore)) {
                Explore(nav)
            }
        }
        item { Spacer(Modifier.height(4.dp)) }
    }
}

/** A popular service on the hero: its label, the services category it opens, its icon. */
private class Popular(val label: Int, val category: String, @param:DrawableRes val icon: Int)

private val popular = listOf(
    Popular(R.string.home_pop_id, "Certificates and IDs", R.drawable.ic_person),
    Popular(R.string.home_pop_business, "Business and Trade", R.drawable.ic_work),
    Popular(R.string.home_pop_education, "Education", R.drawable.ic_school),
    Popular(R.string.home_pop_health, "Health", R.drawable.ic_health),
)

/** Quick searches under the search box, as on bettergov.ph's hero. */
private val quickSearches = listOf(R.string.home_q_national_id, R.string.home_q_birth_certificate, R.string.home_q_business)

/**
 * The blue band at the top of Home, after bettergov.ph's home hero: title,
 * search box, quick-search pills, and a translucent card of popular services.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Hero(nav: HomeNav) {
    // Search lives here on Home, so the header leaves out its search icon.
    HeroBand(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 18.dp)) {
        HeroSearchButton(stringResource(R.string.home_search), nav::search)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            quickSearches.forEach { id ->
                val q = stringResource(id)
                Pill(q) { nav.searchFor(q) }
            }
        }
        GlassCard {
            Text(stringResource(R.string.home_popular), style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(2.dp))
            popular.chunked(2).forEach { row ->
                // Same height across the row, so a two-line name doesn't make its neighbour short.
                Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { p ->
                        Surface(
                            onClick = { nav.services(p.category) },
                            shape = MaterialTheme.shapes.medium,
                            color = HeroGlass,
                            contentColor = Color.White,
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                        ) {
                            Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    Modifier.size(32.dp).background(HeroIconCircle, CircleShape),
                                    contentAlignment = Alignment.Center,
                                ) { Icon(painterResource(p.icon), null, Modifier.size(18.dp)) }
                                Spacer(Modifier.width(8.dp))
                                Text(stringResource(p.label), style = MaterialTheme.typography.labelLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
            Surface(
                onClick = { nav.services(null) },
                shape = MaterialTheme.shapes.medium,
                color = HeroGlass,
                contentColor = Color.White,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    stringResource(R.string.home_view_all_services),
                    Modifier.padding(vertical = 10.dp),
                    style = MaterialTheme.typography.labelLarge,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun Quiet(text: String) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CategoryChips(categories: List<ServiceCategory>, onPick: (String) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        categories.forEach { c -> AssistChip(onClick = { onPick(c.name) }, label = { Text(c.name) }) }
    }
}

private class Link(val label: Int, @param:DrawableRes val icon: Int, val go: () -> Unit)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Explore(nav: HomeNav) {
    val links = listOf(
        Link(R.string.tab_government, R.drawable.ic_government, nav::government),
        Link(R.string.menu_philippines, R.drawable.ic_flag, nav::philippines),
        Link(R.string.menu_travel, R.drawable.ic_flight, nav::travel),
        Link(R.string.menu_holidays, R.drawable.ic_event, nav::holidays),
        Link(R.string.menu_budget, R.drawable.ic_money, nav::budget),
        Link(R.string.menu_transparency, R.drawable.ic_visibility, nav::transparency),
        Link(R.string.menu_charts, R.drawable.ic_chart, nav::charts),
        Link(R.string.menu_more_sites, R.drawable.ic_open_in_new, nav::more),
    )
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        links.forEach { l ->
            AssistChip(
                onClick = l.go,
                label = { Text(stringResource(l.label)) },
                leadingIcon = { Icon(painterResource(l.icon), null, Modifier.size(18.dp)) },
            )
        }
    }
}
