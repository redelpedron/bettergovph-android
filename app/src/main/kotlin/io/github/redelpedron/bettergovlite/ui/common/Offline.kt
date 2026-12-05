package io.github.redelpedron.bettergovlite.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import io.github.redelpedron.bettergovlite.data.OfflineData
import io.github.redelpedron.bettergovlite.data.apiCall
import io.github.redelpedron.bettergovlite.data.apiError

/** The app's bundled data, provided once at the root of the UI. */
val LocalOfflineData = staticCompositionLocalOf<OfflineData> { error("OfflineData is not provided") }

/** Loads bundled data off the main thread; [key] restarts the load. */
@Composable
fun <T> rememberOffline(key: Any? = null, attempt: Int = 0, load: suspend OfflineData.() -> T): UiState<T> {
    val data = LocalOfflineData.current
    val state by produceState<UiState<T>>(UiState.Loading, data, key, attempt) {
        value = UiState.Loading
        value = apiCall { data.load() }.toUiState()
    }
    return state
}

/**
 * Shows [content] once bundled data has loaded. Until then the page shows
 * its band ([title], [subtitle]) over a spinner, or a retry on failure, so
 * it doesn't flash white first (docs/DESIGN.md, "One scroll rule").
 */
@Composable
fun <T> OfflineContent(
    load: suspend OfflineData.() -> T,
    modifier: Modifier = Modifier,
    key: Any? = null,
    title: String? = null,
    subtitle: String? = null,
    content: @Composable (T) -> Unit,
) {
    var attempt by remember(key) { mutableIntStateOf(0) }
    when (val s = rememberOffline(key, attempt, load)) {
        is UiState.Success -> content(s.data)
        else -> HeroPending(s, { attempt++ }, modifier, title, subtitle)
    }
}

/** A failure from [apiCall] as a [UiState]. */
fun <T> Result<T>.toUiState(): UiState<T> = fold(
    onSuccess = { UiState.Success(it) },
    onFailure = { UiState.Failure(it.apiError) },
)
