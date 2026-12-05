package io.github.redelpedron.bettergovlite.ui.weather

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.redelpedron.bettergovlite.R
import io.github.redelpedron.bettergovlite.data.CityWeather
import io.github.redelpedron.bettergovlite.ui.common.SectionHeader
import io.github.redelpedron.bettergovlite.ui.common.Attribution
import io.github.redelpedron.bettergovlite.ui.common.LoaderViewModel
import io.github.redelpedron.bettergovlite.ui.common.UiState
import androidx.compose.ui.platform.LocalConfiguration
import kotlin.math.roundToInt
import io.github.redelpedron.bettergovlite.ui.common.HeroList
import io.github.redelpedron.bettergovlite.ui.common.errorRow
import io.github.redelpedron.bettergovlite.ui.common.loadingRow
import io.github.redelpedron.bettergovlite.ui.common.ListCard
import io.github.redelpedron.bettergovlite.data.Special
import io.github.redelpedron.bettergovlite.ui.common.Refreshable
import io.github.redelpedron.bettergovlite.ui.common.FreshnessNote

@Composable
fun WeatherScreen(viewModel: LoaderViewModel<Special.Snapshot<List<CityWeather>>>, modifier: Modifier = Modifier) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val refreshing by viewModel.refreshing.collectAsStateWithLifecycle()
    Refreshable(refreshing, viewModel::pullRefresh, modifier) {
    HeroList(subtitle = stringResource(R.string.weather_hero_subtitle)) {
        when (val s = state) {
            UiState.Idle, UiState.Loading -> loadingRow()
            is UiState.Failure -> errorRow(s.error, viewModel::refresh)
            is UiState.Success -> {
                item(key = "__section__") { SectionHeader(stringResource(R.string.weather_cities)) }
                item(key = "__fresh__") { FreshnessNote(s.data.status, s.data.fetchedAt) }
                items(s.data.value, key = { it.city }) { Box(Modifier.padding(horizontal = 12.dp, vertical = 4.dp)) { CityCard(it) } }
                item { Attribution(stringResource(R.string.weather_source)) }
            }
        }
    }
    }
}

@Composable
private fun CityCard(city: CityWeather) {
    val locale = LocalConfiguration.current.locales[0]
    val condition = city.weather.firstOrNull()
    ListCard {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(city.city, style = MaterialTheme.typography.titleMedium)
                condition?.let {
                    Text(
                        // The configuration's locale follows language changes while the app runs.
                        it.description.replaceFirstChar { c -> c.titlecase(locale) },
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                Text(
                    stringResource(
                        R.string.weather_details,
                        city.main.humidity,
                        "%.1f".format(java.util.Locale.US, city.wind.speed),
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    "${city.main.temp.roundToInt()}°",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    stringResource(R.string.weather_feels_like, city.main.feelsLike.roundToInt().toString()),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
