package io.github.redelpedron.bettergovlite.ui.common

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.core.net.toUri

/**
 * Links come from bettergov.ph's data and the news feed, so only web pages,
 * calls, texts and e-mail are opened; anything else (file:, content:, other
 * apps' schemes) is ignored.
 */
private val openableSchemes = setOf("https", "http", "tel", "sms", "mailto")

fun Context.openUrl(url: String) {
    val uri = url.trim().toUri()
    if (uri.scheme?.lowercase() !in openableSchemes) return
    try {
        startActivity(Intent(Intent.ACTION_VIEW, uri))
    } catch (_: ActivityNotFoundException) {
        // No app handles it; nothing sensible to fall back to.
    } catch (_: SecurityException) {
        // The handling app refused; same.
    }
}
