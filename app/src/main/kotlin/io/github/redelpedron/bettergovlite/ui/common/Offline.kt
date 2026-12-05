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

/** Shows [content] once bundled data has loaded, with a spinner before and a retry on failure. */
@Composable
fun <T> OfflineContent(
    load: suspend OfflineData.() -> T,
    modifier: Modifier = Modifier,
    key: Any? = null,
    content: @Composable (T) -> Unit,
) {
    var attempt by remember(key) { mutableIntStateOf(0) }
    when (val s = rememberOffline(key, attempt, load)) {
        UiState.Idle, UiState.Loading -> LoadingBox(modifier)
        is UiState.Failure -> ErrorBox(s.error, { attempt++ }, modifier)
        is UiState.Success -> content(s.data)
    }
}

/** A failure from [apiCall] as a [UiState]. */
fun <T> Result<T>.toUiState(): UiState<T> = fold(
    onSuccess = { UiState.Success(it) },
    onFailure = { UiState.Failure(it.apiError) },
)
