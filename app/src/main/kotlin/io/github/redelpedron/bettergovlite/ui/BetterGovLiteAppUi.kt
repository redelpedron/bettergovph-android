package io.github.redelpedron.bettergovlite.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CenterAlignedTopAppBar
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
import io.github.redelpedron.bettergovlite.data.ForexResponse
import io.github.redelpedron.bettergovlite.ui.about.AboutScreen
import io.github.redelpedron.bettergovlite.ui.common.LoaderViewModel
import io.github.redelpedron.bettergovlite.ui.forex.ForexScreen
import io.github.redelpedron.bettergovlite.ui.search.SearchScreen
import io.github.redelpedron.bettergovlite.ui.search.SearchViewModel
import io.github.redelpedron.bettergovlite.ui.theme.EdNavy
import io.github.redelpedron.bettergovlite.ui.weather.WeatherScreen

private enum class Tab(@StringRes val label: Int, @DrawableRes val icon: Int) {
    Search(R.string.tab_search, R.drawable.ic_search),
    Forex(R.string.tab_forex, R.drawable.ic_money),
    Weather(R.string.tab_weather, R.drawable.ic_cloud),
    About(R.string.tab_about, R.drawable.ic_info),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BetterGovLiteAppUi(api: BetterGovApi) {
    var tab by rememberSaveable { mutableStateOf(Tab.Search) }

    // View models live as long as the activity, so switching tabs keeps
    // results and doesn't refetch.
    val searchVm = viewModel { SearchViewModel(api) }
    val forexVm = viewModel(key = "forex") { LoaderViewModel<ForexResponse> { api.forex() } }
    val weatherVm = viewModel(key = "weather") { LoaderViewModel<List<CityWeather>> { api.weather() } }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Wordmark() },
                actions = {
                    val refresh: (() -> Unit)? = when (tab) {
                        Tab.Forex -> forexVm::refresh
                        Tab.Weather -> weatherVm::refresh
                        else -> null
                    }
                    if (refresh != null) {
                        IconButton(onClick = refresh) {
                            Icon(painterResource(R.drawable.ic_refresh), stringResource(R.string.refresh))
                        }
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    // Navy in light and dark mode: the white wordmark needs it.
                    containerColor = EdNavy,
                    titleContentColor = Color.White,
                    actionIconContentColor = Color.White,
                ),
            )
        },
        bottomBar = {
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
        },
    ) { padding ->
        val modifier = Modifier.fillMaxSize().padding(padding)
        when (tab) {
            Tab.Search -> SearchScreen(searchVm, modifier)
            Tab.Forex -> ForexScreen(forexVm, modifier)
            Tab.Weather -> WeatherScreen(weatherVm, modifier)
            Tab.About -> AboutScreen(modifier)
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
        Text(
            stringResource(R.string.lite_suffix),
            style = MaterialTheme.typography.titleMedium,
        )
    }
}
