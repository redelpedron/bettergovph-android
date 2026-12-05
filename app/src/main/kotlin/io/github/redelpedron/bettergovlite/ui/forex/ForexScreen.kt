package io.github.redelpedron.bettergovlite.ui.forex

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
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
import io.github.redelpedron.bettergovlite.data.ForexRate
import io.github.redelpedron.bettergovlite.data.ForexResponse
import io.github.redelpedron.bettergovlite.ui.common.SectionHeader
import io.github.redelpedron.bettergovlite.ui.common.Attribution
import io.github.redelpedron.bettergovlite.ui.common.LoaderViewModel
import io.github.redelpedron.bettergovlite.ui.common.UiState
import java.text.NumberFormat
import java.util.Locale
import io.github.redelpedron.bettergovlite.ui.common.HeroList
import io.github.redelpedron.bettergovlite.ui.common.errorRow
import io.github.redelpedron.bettergovlite.ui.common.loadingRow
import io.github.redelpedron.bettergovlite.ui.common.HeroStat
import io.github.redelpedron.bettergovlite.data.Special
import io.github.redelpedron.bettergovlite.ui.common.Refreshable
import io.github.redelpedron.bettergovlite.ui.common.FreshnessNote

@Composable
fun ForexScreen(viewModel: LoaderViewModel<Special.Snapshot<ForexResponse>>, modifier: Modifier = Modifier) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val refreshing by viewModel.refreshing.collectAsStateWithLifecycle()
    val snapshot = (state as? UiState.Success)?.data
    val data = snapshot?.value
    Refreshable(refreshing, viewModel::pullRefresh, modifier) {
    HeroList(
        subtitle = data?.let { stringResource(R.string.forex_hero_subtitle, it.metadata.source) },
        hero = {
            // The most-asked rates as figures on the band.
            val top = listOf("USD", "EUR", "JPY").mapNotNull { s -> data?.rates?.firstOrNull { it.symbol == s && it.phpEquivalent != null } }
            if (top.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    top.forEach { r -> HeroStat("₱" + pesoFormat.format(r.phpEquivalent), "1 ${r.symbol}", Modifier.weight(1f)) }
                }
            }
        },
    ) {
        when (val s = state) {
            UiState.Idle, UiState.Loading -> loadingRow()
            is UiState.Failure -> errorRow(s.error, viewModel::refresh)
            is UiState.Success -> {
                item(key = "__section__") { SectionHeader(stringResource(R.string.forex_all_rates)) }
                item(key = "__fresh__") { FreshnessNote(s.data.status, s.data.fetchedAt) }
                items(s.data.value.rates) { rate ->
                    RateRow(rate)
                    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                }
                item { Attribution(stringResource(R.string.forex_source, s.data.value.metadata.source)) }
            }
        }
    }
    }
}

private val pesoFormat: NumberFormat = NumberFormat.getNumberInstance(Locale.US).apply {
    minimumFractionDigits = 2
    maximumFractionDigits = 4
}

@Composable
private fun RateRow(rate: ForexRate) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(rate.symbol, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            Text(
                "${rate.country} · ${rate.currency}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        rate.phpEquivalent?.let {
            Text(
                stringResource(R.string.forex_rate, rate.symbol, pesoFormat.format(it)),
                style = MaterialTheme.typography.bodyLarge,
            )
        }
    }
}
