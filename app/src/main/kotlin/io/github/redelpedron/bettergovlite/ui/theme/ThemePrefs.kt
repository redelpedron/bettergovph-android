package io.github.redelpedron.bettergovlite.ui.theme

import android.content.Context
import androidx.compose.runtime.staticCompositionLocalOf
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * The theme choice, kept in SharedPreferences: one small value read at start,
 * so it needs no extra library. Light is the default, as bettergov.ph is light.
 */
class ThemePrefs(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("display", Context.MODE_PRIVATE)
    private val _mode = MutableStateFlow(
        prefs.getString(KEY, null)?.let { s -> ThemeMode.entries.firstOrNull { it.name == s } } ?: ThemeMode.Light,
    )
    val mode: StateFlow<ThemeMode> = _mode.asStateFlow()

    fun set(mode: ThemeMode) {
        prefs.edit().putString(KEY, mode.name).apply()
        _mode.value = mode
    }

    private companion object {
        const val KEY = "theme"
    }
}

val LocalThemePrefs = staticCompositionLocalOf<ThemePrefs?> { null }
