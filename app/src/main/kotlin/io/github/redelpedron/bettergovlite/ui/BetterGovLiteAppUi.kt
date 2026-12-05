package io.github.redelpedron.bettergovlite.ui

import android.app.Application
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.toMutableStateList
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.HorizontalDivider
import io.github.redelpedron.bettergovlite.ui.theme.LocalThemePrefs
import io.github.redelpedron.bettergovlite.ui.theme.ThemeDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.redelpedron.bettergovlite.R
import io.github.redelpedron.bettergovlite.OpenAt
import androidx.compose.foundation.layout.Column
import io.github.redelpedron.bettergovlite.ui.common.OfflineBanner
import androidx.compose.runtime.LaunchedEffect
import io.github.redelpedron.bettergovlite.data.Budget
import io.github.redelpedron.bettergovlite.data.BetterGovApi
import io.github.redelpedron.bettergovlite.data.CityWeather
import io.github.redelpedron.bettergovlite.data.ForexResponse
import io.github.redelpedron.bettergovlite.data.OfflineDirectory
import io.github.redelpedron.bettergovlite.data.SearchResult
import io.github.redelpedron.bettergovlite.data.ServiceCategory
import io.github.redelpedron.bettergovlite.ui.about.AboutScreen
import io.github.redelpedron.bettergovlite.ui.common.AppBottomBar
import io.github.redelpedron.bettergovlite.ui.common.AppHeader
import io.github.redelpedron.bettergovlite.ui.common.BottomItem
import io.github.redelpedron.bettergovlite.ui.common.LoaderViewModel
import io.github.redelpedron.bettergovlite.ui.common.LocalSubPages
import io.github.redelpedron.bettergovlite.ui.common.SubPages
import io.github.redelpedron.bettergovlite.ui.common.LocalOfflineData
import io.github.redelpedron.bettergovlite.ui.common.OfflineContent
import io.github.redelpedron.bettergovlite.ui.common.QueryViewModel
import io.github.redelpedron.bettergovlite.ui.forex.ForexScreen
import io.github.redelpedron.bettergovlite.ui.government.GovernmentScreen
import io.github.redelpedron.bettergovlite.ui.holidays.HolidaysScreen
import io.github.redelpedron.bettergovlite.ui.home.HomeNav
import io.github.redelpedron.bettergovlite.ui.home.HomeScreen
import io.github.redelpedron.bettergovlite.ui.hotlines.HotlinesScreen
import io.github.redelpedron.bettergovlite.ui.news.NewsScreen
import io.github.redelpedron.bettergovlite.ui.news.NewsViewModel
import io.github.redelpedron.bettergovlite.ui.philippines.PhilippinesScreen
import io.github.redelpedron.bettergovlite.ui.projects.ContractorViewModel
import io.github.redelpedron.bettergovlite.ui.projects.ProjectsTab
import io.github.redelpedron.bettergovlite.ui.projects.ProjectsViewModel
import io.github.redelpedron.bettergovlite.ui.search.SearchScreen
import io.github.redelpedron.bettergovlite.ui.services.ServicesScreen
import io.github.redelpedron.bettergovlite.ui.transparency.TransparencyScreen
import io.github.redelpedron.bettergovlite.ui.more.MoreScreen
import io.github.redelpedron.bettergovlite.ui.charts.ChartsScreen
import io.github.redelpedron.bettergovlite.ui.travel.TravelScreen
import io.github.redelpedron.bettergovlite.ui.budget.BudgetScreen
import io.github.redelpedron.bettergovlite.ui.budget.BudgetViewModel
import io.github.redelpedron.bettergovlite.ui.weather.WeatherScreen
import io.github.redelpedron.bettergovlite.update.UpdateDialogs
import io.github.redelpedron.bettergovlite.update.UpdateViewModel
import io.github.redelpedron.bettergovlite.data.Special
import io.github.redelpedron.bettergovlite.data.apiCall
import io.github.redelpedron.bettergovlite.ui.audits.AuditsScreen
import io.github.redelpedron.bettergovlite.ui.audits.AuditsViewModel
import io.github.redelpedron.bettergovlite.ui.common.rememberAvailability

/** The main sections, as on bettergov.ph. */
private enum class Tab(@StringRes val label: Int, @DrawableRes val icon: Int) {
    Home(R.string.tab_home, R.drawable.ic_home),
    Services(R.string.tab_services, R.drawable.ic_services),
    Hotlines(R.string.tab_hotlines, R.drawable.ic_hotlines),
    Government(R.string.tab_government, R.drawable.ic_government),
    Projects(R.string.tab_projects, R.drawable.ic_projects),
}

/**
 * Screens over the tabs: search (header icon) and the overflow menu's minor
 * screens. [group] splits the menu with dividers: reading, public money,
 * daily figures, the app.
 */
private enum class Extra(@StringRes val label: Int, @DrawableRes val icon: Int, val group: Int, val inMenu: Boolean = true) {
    Search(R.string.tab_search, R.drawable.ic_search, 0, inMenu = false),
    News(R.string.menu_news, R.drawable.ic_news, 0),
    Holidays(R.string.menu_holidays, R.drawable.ic_event, 0),
    Philippines(R.string.menu_philippines, R.drawable.ic_flag, 0),
    Travel(R.string.menu_travel, R.drawable.ic_flight, 0),
    Budget(R.string.menu_budget, R.drawable.ic_money, 1),
    Audits(R.string.menu_audits, R.drawable.ic_fact_check, 1),
    Transparency(R.string.menu_transparency, R.drawable.ic_visibility, 1),
    Charts(R.string.menu_charts, R.drawable.ic_chart, 1),
    More(R.string.menu_more_sites, R.drawable.ic_open_in_new, 1),
    Forex(R.string.menu_forex, R.drawable.ic_currency_exchange, 2),
    Weather(R.string.menu_weather, R.drawable.ic_cloud, 2),
    About(R.string.menu_about, R.drawable.ic_info, 3),
}

@Composable
fun BetterGovLiteAppUi(api: BetterGovApi, openAt: OpenAt? = null, onOpened: () -> Unit = {}) {
    var tab by rememberSaveable { mutableStateOf(Tab.Home) }
    var newsArticle by rememberSaveable { mutableStateOf<Int?>(null) }
    // Screens opened over the tabs, newest last: Back closes the top one and
    // shows the one it was opened from (docs/DESIGN.md, "Back").
    val stack: SnapshotStateList<Extra> = rememberSaveable(
        saver = listSaver({ list -> list.map { it.name } }, { names -> names.map { Extra.valueOf(it) }.toMutableStateList() }),
    ) { mutableStateListOf() }
    // Each tab and each open screen keeps its scroll and inputs while it is
    // covered, and gets them back when shown again.
    val pages = rememberSaveableStateHolder()
    val subPages = remember { SubPages() }
    fun drop(e: Extra) {
        stack.remove(e)
        pages.removeState("extra-" + e.name)
    }
    fun open(e: Extra) {
        if (stack.lastOrNull() == e) return
        drop(e)
        stack.add(e)
    }
    fun close() {
        stack.lastOrNull()?.let(::drop)
    }
    fun closeAll() {
        stack.toList().forEach(::drop)
    }
    // Public audits' entry points follow its site: hidden while it can't be
    // reached and nothing is kept (docs/DESIGN.md, special sections).
    val auditsEntry = rememberAvailability("audits") { apiCall { api.auditsAvailability() }.getOrDefault(Special.Availability.Hidden) }
    val auditsShown = auditsEntry != Special.Availability.Hidden || stack.contains(Extra.Audits)
    var menuOpen by rememberSaveable { mutableStateOf(false) }
    var themeDialog by rememberSaveable { mutableStateOf(false) }
    val themePrefs = LocalThemePrefs.current
    if (themeDialog && themePrefs != null) ThemeDialog(themePrefs) { themeDialog = false }

    // View models live as long as the activity, so switching tabs keeps
    // results. Minor screens load only when first opened.
    val categoriesVm = viewModel(key = "categories") {
        LoaderViewModel<List<ServiceCategory>> { api.serviceCategories() }
    }
    // Home's overview shows the latest enacted budget from People's Budget.
    val gaaTotalsVm = viewModel(key = "gaaTotals") {
        LoaderViewModel<List<Budget.GaaYearTotal>> { api.gaaNational() }
    }
    val servicesVm = viewModel(key = "services") {
        QueryViewModel<String?, SearchResult>(null, 0) { q, c -> if (c == null) emptyList() else api.services(c, q) }
    }
    val context = LocalContext.current.applicationContext
    val offline = LocalOfflineData.current
    val governmentVm = viewModel(key = "government") {
        LoaderViewModel<List<OfflineDirectory.Section>> { offline.directory() }
    }
    val searchVm = viewModel(key = "search") {
        QueryViewModel<Unit, SearchResult>(Unit, 2) { q, _ -> api.search(q) }
    }

    // Shared by Home's preview and the News screen, so the list loads once.
    val newsVm = viewModel(key = "news") { NewsViewModel(api::news, api::newsArticle) }

    val updateVm = viewModel(key = "updates") { UpdateViewModel(context as Application, api) }
    UpdateDialogs(updateVm)

    // A launcher shortcut or the Quick Settings tile names a page to show.
    LaunchedEffect(openAt) {
        when (openAt) {
            null -> return@LaunchedEffect
            OpenAt.Hotlines -> { closeAll(); tab = Tab.Hotlines }
            OpenAt.Search -> open(Extra.Search)
            OpenAt.Holidays -> open(Extra.Holidays)
        }
        onOpened()
    }

    val current = stack.lastOrNull()
    if (current != null) BackHandler { close() }
    // Back from another tab returns Home before leaving the app.
    BackHandler(enabled = current == null && tab != Tab.Home) { tab = Tab.Home }

    val backDispatcher = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher
    CompositionLocalProvider(LocalSubPages provides subPages) {
    Scaffold(
        topBar = {
            // The offline strip sits under the header, the one place offline is shown.
            Column {
            AppHeader(
                title = current?.let { stringResource(it.label) },
                // The arrow does what the phone's Back does: up one level.
                onBack = if (current != null || subPages.any) ({ backDispatcher?.onBackPressed() }) else null,
            ) {
                // Home has its own search box in the hero; elsewhere the header carries search.
                if (current != Extra.Search && !(current == null && tab == Tab.Home)) {
                    IconButton(onClick = { open(Extra.Search) }) {
                        Icon(painterResource(R.drawable.ic_search), stringResource(R.string.tab_search))
                    }
                }
                Box {
                    IconButton(onClick = { menuOpen = true }) {
                        Icon(painterResource(R.drawable.ic_more_vert), stringResource(R.string.menu_more))
                    }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        val menu = Extra.entries.filter { it.inMenu && (it != Extra.Audits || auditsShown) }
                        menu.forEachIndexed { i, e ->
                            if (i > 0 && menu[i - 1].group != e.group) HorizontalDivider()
                            DropdownMenuItem(
                                text = { Text(stringResource(e.label), style = MaterialTheme.typography.bodyLarge) },
                                leadingIcon = {
                                    Icon(painterResource(e.icon), contentDescription = null, Modifier.size(20.dp))
                                },
                                onClick = {
                                    menuOpen = false
                                    newsArticle = null
                                    open(e)
                                },
                            )
                        }
                        // Display, last: the theme choice opens a small dialog.
                        if (themePrefs != null) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.menu_theme), style = MaterialTheme.typography.bodyLarge) },
                                leadingIcon = { Icon(painterResource(R.drawable.ic_contrast), contentDescription = null, Modifier.size(20.dp)) },
                                onClick = {
                                    menuOpen = false
                                    themeDialog = true
                                },
                            )
                        }
                    }
                }
            }
            OfflineBanner()
            }
        },
        bottomBar = {
            if (current == null) {
                AppBottomBar(
                    items = Tab.entries.map { BottomItem(stringResource(it.label), it.icon) },
                    selected = tab.ordinal,
                    onSelect = { tab = Tab.entries[it] },
                )
            }
        },
    ) { padding ->
        val modifier = Modifier.fillMaxSize().padding(padding)
        // A short fade between pages; Compose follows the phone's animation setting.
        Crossfade(targetState = current to tab, label = "page") { (shownExtra, shownTab) ->
        pages.SaveableStateProvider(shownExtra?.let { "extra-" + it.name } ?: ("tab-" + shownTab.name)) {
        when (shownExtra) {
            Extra.Forex -> ForexScreen(
                viewModel(key = "forex") { LoaderViewModel<Special.Snapshot<ForexResponse>>({ api.forex(force = true) }) { api.forex() } },
                modifier,
            )
            Extra.Weather -> WeatherScreen(
                viewModel(key = "weather") { LoaderViewModel<Special.Snapshot<List<CityWeather>>>({ api.weather(force = true) }) { api.weather() } },
                modifier,
            )
            Extra.News -> NewsScreen(newsVm, modifier, startArticle = newsArticle, onExit = ::close)
            Extra.Search -> SearchScreen(searchVm, onHolidays = { open(Extra.Holidays) }, modifier = modifier)
            Extra.Holidays -> HolidaysScreen(modifier)
            Extra.Philippines -> PhilippinesScreen(modifier)
            Extra.Travel -> TravelScreen(modifier)
            Extra.Budget -> BudgetScreen(viewModel(key = "budget") { BudgetViewModel(api, offline) }, api, modifier)
            Extra.Audits -> AuditsScreen(viewModel(key = "audits") { AuditsViewModel(api) }, api, modifier)
            Extra.Transparency -> TransparencyScreen(
                modifier,
                onPeoplesBudget = { open(Extra.Budget) },
                onMore = { open(Extra.More) },
                onAudits = if (auditsShown) ({ open(Extra.Audits) }) else null,
            )
            Extra.Charts -> ChartsScreen(
                api,
                gaaTotalsVm,
                onProjects = { closeAll(); tab = Tab.Projects },
                onMore = { open(Extra.More) },
                modifier = modifier,
            )
            Extra.More -> MoreScreen(modifier)
            Extra.About -> AboutScreen(updateVm, modifier)
            null -> when (shownTab) {
                Tab.Services -> ServicesScreen(categoriesVm, servicesVm, modifier)
                Tab.Hotlines -> HotlinesScreen(modifier)
                Tab.Government -> GovernmentScreen(governmentVm, modifier)
                // Created on first visit, once the bundled filter lists are read.
                Tab.Projects -> OfflineContent(
                    { floodLookups() },
                    modifier,
                    title = stringResource(R.string.projects_hero_title),
                    subtitle = stringResource(R.string.projects_hero_subtitle),
                ) { lookups ->
                    ProjectsTab(
                        viewModel(key = "projects") { ProjectsViewModel(api, lookups) },
                        viewModel(key = "contractor") { ContractorViewModel(api) },
                        modifier,
                    )
                }
                Tab.Home -> HomeScreen(
                    newsVm,
                    categoriesVm,
                    gaaTotalsVm,
                    object : HomeNav {
                        override fun search() { open(Extra.Search) }
                        override fun searchFor(query: String) {
                            searchVm.onQueryChange(query)
                            open(Extra.Search)
                        }
                        override fun hotlines() { tab = Tab.Hotlines }
                        override fun holidays() { open(Extra.Holidays) }
                        override fun news(articleId: Int?) {
                            newsArticle = articleId
                            open(Extra.News)
                        }
                        override fun services(category: String?) {
                            servicesVm.onFilterChange(category)
                            tab = Tab.Services
                        }
                        override fun projects() { tab = Tab.Projects }
                        override fun government() { tab = Tab.Government }
                        override fun philippines() { open(Extra.Philippines) }
                        override fun travel() { open(Extra.Travel) }
                        override fun transparency() { open(Extra.Transparency) }
                        override fun budget() { open(Extra.Budget) }
                        override fun more() { open(Extra.More) }
                        override fun charts() { open(Extra.Charts) }
                        override fun audits() { open(Extra.Audits) }
                        override val showAudits get() = auditsShown
                    },
                    modifier,
                )
            }
        }
    }
    }
    }
}
}
