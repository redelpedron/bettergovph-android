package io.github.redelpedron.bettergovlite.ui

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.redelpedron.bettergovlite.R
import io.github.redelpedron.bettergovlite.data.BetterGovApi
import io.github.redelpedron.bettergovlite.data.CityWeather
import io.github.redelpedron.bettergovlite.data.DirectoryEntry
import io.github.redelpedron.bettergovlite.data.DirectoryFilter
import io.github.redelpedron.bettergovlite.data.FloodProject
import io.github.redelpedron.bettergovlite.data.ForexResponse
import io.github.redelpedron.bettergovlite.data.SearchResult
import io.github.redelpedron.bettergovlite.data.ServiceCategory
import io.github.redelpedron.bettergovlite.ui.about.AboutScreen
import io.github.redelpedron.bettergovlite.ui.common.LoaderViewModel
import io.github.redelpedron.bettergovlite.ui.common.QueryViewModel
import io.github.redelpedron.bettergovlite.ui.directory.DirectoryScreen
import io.github.redelpedron.bettergovlite.ui.forex.ForexScreen
import io.github.redelpedron.bettergovlite.ui.projects.ProjectsScreen
import io.github.redelpedron.bettergovlite.ui.search.SearchScreen
import io.github.redelpedron.bettergovlite.ui.services.ServicesScreen
import io.github.redelpedron.bettergovlite.ui.theme.EdNavy
import io.github.redelpedron.bettergovlite.ui.weather.WeatherScreen

/** The main sections, as on bettergov.ph. */
private enum class Tab(@StringRes val label: Int, @DrawableRes val icon: Int) {
    Services(R.string.tab_services, R.drawable.ic_services),
    Government(R.string.tab_government, R.drawable.ic_government),
    Projects(R.string.tab_projects, R.drawable.ic_projects),
    Search(R.string.tab_search, R.drawable.ic_search),
}

/** Minor screens, reached from the overflow menu. */
private enum class Extra(@StringRes val label: Int, @DrawableRes val icon: Int) {
    Forex(R.string.menu_forex, R.drawable.ic_money),
    Weather(R.string.menu_weather, R.drawable.ic_cloud),
    About(R.string.menu_about, R.drawable.ic_info),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BetterGovLiteAppUi(api: BetterGovApi) {
    var tab by rememberSaveable { mutableStateOf(Tab.Services) }
    var extra by rememberSaveable { mutableStateOf<Extra?>(null) }
    var menuOpen by rememberSaveable { mutableStateOf(false) }

    // View models live as long as the activity, so switching tabs keeps
    // results. Minor screens load only when first opened.
    val categoriesVm = viewModel(key = "categories") {
        LoaderViewModel<List<ServiceCategory>> { api.serviceCategories() }
    }
    val servicesVm = viewModel(key = "services") {
        QueryViewModel<String?, SearchResult>(null, 0) { q, c -> if (c == null) emptyList() else api.services(c, q) }
    }
    val directoryVm = viewModel(key = "directory") {
        QueryViewModel<DirectoryFilter, DirectoryEntry>(DirectoryFilter.All, 0) { q, f -> api.directory(q, f) }
    }
    val projectsVm = viewModel(key = "projects") {
        QueryViewModel<Unit, FloodProject>(Unit, 0) { q, _ -> api.floodProjects(q) }
    }
    val searchVm = viewModel(key = "search") {
        QueryViewModel<Unit, SearchResult>(Unit, 2) { q, _ -> api.search(q) }
    }

    val current = extra
    if (current != null) BackHandler { extra = null }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { if (current == null) Wordmark() else Text(stringResource(current.label)) },
                navigationIcon = {
                    if (current != null) {
                        IconButton(onClick = { extra = null }) {
                            Icon(painterResource(R.drawable.ic_arrow_back), stringResource(R.string.back))
                        }
                    }
                },
                actions = {
                    Box {
                        IconButton(onClick = { menuOpen = true }) {
                            Icon(painterResource(R.drawable.ic_more_vert), stringResource(R.string.menu_more))
                        }
                        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                            Extra.entries.forEach { e ->
                                DropdownMenuItem(
                                    text = { Text(stringResource(e.label)) },
                                    leadingIcon = { Icon(painterResource(e.icon), contentDescription = null) },
                                    onClick = {
                                        menuOpen = false
                                        extra = e
                                    },
                                )
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    // Navy in light and dark mode: the white wordmark needs it.
                    containerColor = EdNavy,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White,
                    actionIconContentColor = Color.White,
                ),
            )
        },
        bottomBar = {
            if (current == null) {
                NavigationBar {
                    Tab.entries.forEach { t ->
                        NavigationBarItem(
                            selected = tab == t,
                            onClick = { tab = t },
                            icon = { Icon(painterResource(t.icon), contentDescription = null) },
                            label = { Text(stringResource(t.label)) },
                        )
                    }
                }
            }
        },
    ) { padding ->
        val modifier = Modifier.fillMaxSize().padding(padding)
        when (current) {
            Extra.Forex -> ForexScreen(
                viewModel(key = "forex") { LoaderViewModel<ForexResponse> { api.forex() } },
                modifier,
            )
            Extra.Weather -> WeatherScreen(
                viewModel(key = "weather") { LoaderViewModel<List<CityWeather>> { api.weather() } },
                modifier,
            )
            Extra.About -> AboutScreen(modifier)
            null -> when (tab) {
                Tab.Services -> ServicesScreen(categoriesVm, servicesVm, modifier)
                Tab.Government -> DirectoryScreen(directoryVm, modifier)
                Tab.Projects -> ProjectsScreen(projectsVm, modifier)
                Tab.Search -> SearchScreen(searchVm, modifier)
            }
        }
    }
}

/** The site's white BetterGov.PH wordmark on the navy bar, plus "lite". */
@Composable
private fun Wordmark() {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Image(
            painter = painterResource(R.drawable.bettergov_wordmark_white),
            contentDescription = stringResource(R.string.app_name),
            modifier = Modifier.height(28.dp),
        )
        Text(stringResource(R.string.lite_suffix), style = MaterialTheme.typography.titleMedium)
    }
}
