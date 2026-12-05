package io.github.redelpedron.bettergovlite.ui.common

import android.content.ActivityNotFoundException
import android.content.Context
import androidx.browser.customtabs.CustomTabColorSchemeParams
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.net.toUri

/**
 * Opens a web page in a Custom Tab (the browser drawn over the app, with the
 * app's blue toolbar), so Back returns here. Falls back to the default browser when no
 * browser supports Custom Tabs. Only https pages.
 */
fun Context.openInTab(url: String, toolbar: Color) {
    val uri = url.trim().toUri()
    if (uri.scheme?.lowercase() != "https") return
    val tab = CustomTabsIntent.Builder()
        .setShowTitle(true)
        .setDefaultColorSchemeParams(CustomTabColorSchemeParams.Builder().setToolbarColor(toolbar.toArgb()).build())
        .build()
    try {
        tab.launchUrl(this, uri)
    } catch (_: ActivityNotFoundException) {
        viewUri(uri)
    } catch (_: SecurityException) {
        viewUri(uri)
    }
}

/** The band's light-theme blue, for Custom Tab toolbars opened outside a composable. */
internal val BandBlue = Color(0xFF0B4FD9)
