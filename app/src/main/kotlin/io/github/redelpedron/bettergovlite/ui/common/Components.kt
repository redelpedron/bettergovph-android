package io.github.redelpedron.bettergovlite.ui.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.redelpedron.bettergovlite.R
import io.github.redelpedron.bettergovlite.data.ApiError

@Composable
fun LoadingBox(modifier: Modifier = Modifier, delayed: Boolean = false) {
    // A delayed spinner shows only when loading is slow, so built-in data that
    // is ready in a moment never flashes one.
    var show by remember { mutableStateOf(!delayed) }
    if (delayed) LaunchedEffect(Unit) { delay(SPINNER_DELAY_MS); show = true }
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        if (show) CircularProgressIndicator()
    }
}

private const val SPINNER_DELAY_MS = 400L

@Composable
fun ErrorBox(error: ApiError, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    val online = LocalOnline.current
    // A failure for want of a connection tries again by itself once the phone is back online.
    if (error == ApiError.Network) RetryWhenBackOnline(onRetry)
    val message = when (error) {
        ApiError.Network -> stringResource(if (online) R.string.error_network else R.string.error_offline)
        ApiError.RateLimited -> stringResource(R.string.error_rate_limited)
        is ApiError.Http -> stringResource(R.string.error_unavailable, error.code)
        ApiError.Parse, ApiError.Unknown -> stringResource(R.string.error_unknown)
    }
    Column(
        modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(message, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
        Button(onClick = onRetry) { Text(stringResource(R.string.retry)) }
    }
}

/** Required credit line for CC BY-NC-ND content and its upstream source. */
@Composable
fun Attribution(source: String?, modifier: Modifier = Modifier) {
    Column(modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
        if (source != null) {
            Text(source, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(
            stringResource(R.string.data_attribution),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
