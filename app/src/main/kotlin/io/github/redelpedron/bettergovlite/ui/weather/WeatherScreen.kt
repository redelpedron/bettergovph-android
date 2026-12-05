package io.github.redelpedron.bettergovlite.ui.weather

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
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
import io.github.redelpedron.bettergovlite.ui.common.Attribution
import io.github.redelpedron.bettergovlite.ui.common.ErrorBox
import io.github.redelpedron.bettergovlite.ui.common.LoaderViewModel
import io.github.redelpedron.bettergovlite.ui.common.LoadingBox
import io.github.redelpedron.bettergovlite.ui.common.UiState
import androidx.compose.ui.text.capitalize
import androidx.compose.ui.text.intl.Locale
import kotlin.math.roundToInt
import io.github.redelpedron.bettergovlite.ui.common.HeroBand

@Composable
fun WeatherScreen(viewModel: LoaderViewModel<List<CityWeather>>, modifier: Modifier = Modifier) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    when (val s = state) {
        UiState.Idle, UiState.Loading -> LoadingBox(modifier)
        is UiState.Failure -> ErrorBox(s.error, viewModel::refresh, modifier)
        is UiState.Success -> LazyColumn(
            modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item { HeroBand(subtitle = stringResource(R.string.weather_hero_subtitle)) }
            items(s.data, key = { it.city }) { Box(Modifier.padding(horizontal = 12.dp)) { CityCard(it) } }
            item { Attribution(stringResource(R.string.weather_source)) }
        }
    }
}

@Composable
private fun CityCard(city: CityWeather) {
    val condition = city.weather.firstOrNull()
    OutlinedCard(
        Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(city.city, style = MaterialTheme.typography.titleMedium)
                condition?.let {
                    Text(
                        // Compose's Locale.current follows locale changes; java.util's doesn't.
                        it.description.capitalize(Locale.current),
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
