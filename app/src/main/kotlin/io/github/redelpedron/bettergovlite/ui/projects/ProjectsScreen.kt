package io.github.redelpedron.bettergovlite.ui.projects

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.redelpedron.bettergovlite.R
import io.github.redelpedron.bettergovlite.data.FloodProject
import io.github.redelpedron.bettergovlite.data.SearchHitMapper
import io.github.redelpedron.bettergovlite.ui.common.Attribution
import io.github.redelpedron.bettergovlite.ui.common.ErrorBox
import io.github.redelpedron.bettergovlite.ui.common.Hint
import io.github.redelpedron.bettergovlite.ui.common.LoadingBox
import io.github.redelpedron.bettergovlite.ui.common.QueryViewModel
import io.github.redelpedron.bettergovlite.ui.common.SearchField
import io.github.redelpedron.bettergovlite.ui.common.TypeFlag
import io.github.redelpedron.bettergovlite.ui.common.UiState
import io.github.redelpedron.bettergovlite.ui.common.openUrl
import java.text.NumberFormat
import java.util.Locale

private val pesos: NumberFormat = NumberFormat.getNumberInstance(Locale.US).apply { maximumFractionDigits = 0 }

/** Flood control projects, as on bettergov.ph/flood-control-projects. */
@Composable
fun ProjectsScreen(viewModel: QueryViewModel<Unit, FloodProject>, modifier: Modifier = Modifier) {
    val query by viewModel.query.collectAsStateWithLifecycle()
    val state by viewModel.results.collectAsStateWithLifecycle()
    val context = LocalContext.current

    Column(modifier.fillMaxSize()) {
        SearchField(query, viewModel::onQueryChange, stringResource(R.string.projects_hint))
        when (val s = state) {
            UiState.Idle, UiState.Loading -> LoadingBox()
            is UiState.Failure -> ErrorBox(s.error, onRetry = viewModel::retry)
            is UiState.Success ->
                if (s.data.isEmpty()) {
                    Hint(stringResource(R.string.search_no_results, query.trim()))
                } else {
                    LazyColumn(
                        Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(s.data, key = { it.id }) { ProjectCard(it) }
                        item {
                            TextButton(onClick = { context.openUrl(SearchHitMapper.SITE + "/flood-control-projects") }) {
                                Text(stringResource(R.string.projects_open_site))
                            }
                            Attribution(stringResource(R.string.projects_source))
                        }
                    }
                }
        }
    }
}

@Composable
private fun ProjectCard(p: FloodProject) {
    OutlinedCard(
        Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            listOfNotNull(p.typeOfWork, p.year).joinToString(" · ").takeIf { it.isNotEmpty() }?.let { TypeFlag(it) }
            Text(p.description, style = MaterialTheme.typography.titleMedium)
            p.location?.let {
                Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            p.contractor?.let {
                Text(stringResource(R.string.projects_contractor, it), style = MaterialTheme.typography.bodySmall)
            }
            p.cost?.let {
                Text(
                    "₱" + pesos.format(it),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}
