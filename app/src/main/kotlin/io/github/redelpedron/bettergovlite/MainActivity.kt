package io.github.redelpedron.bettergovlite

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.redelpedron.bettergovlite.ui.BetterGovLiteAppUi
import io.github.redelpedron.bettergovlite.ui.common.LocalCommonsPhotos
import io.github.redelpedron.bettergovlite.ui.common.LocalOfflineData
import io.github.redelpedron.bettergovlite.ui.common.LocalSaved
import io.github.redelpedron.bettergovlite.ui.theme.BetterGovLiteTheme
import io.github.redelpedron.bettergovlite.ui.theme.LocalThemePrefs
import io.github.redelpedron.bettergovlite.ui.theme.ThemeMode

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = application as BetterGovLiteApp
        setContent {
            val mode by app.themePrefs.mode.collectAsStateWithLifecycle()
            val dark = when (mode) {
                ThemeMode.System -> isSystemInDarkTheme()
                ThemeMode.Light -> false
                ThemeMode.Dark -> true
            }
            // Bar icons follow the header and bottom bar: dark icons on light, light on dark.
            LaunchedEffect(dark) {
                val style = if (dark) SystemBarStyle.dark(Color.TRANSPARENT) else SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            }
            BetterGovLiteTheme(mode) {
                CompositionLocalProvider(LocalOfflineData provides app.offline, LocalThemePrefs provides app.themePrefs, LocalCommonsPhotos provides app.photos, LocalSaved provides app.saved) {
                    BetterGovLiteAppUi(app.api)
                }
            }
        }
    }
}
