package io.github.redelpedron.bettergovlite.ui.common

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.net.toUri

/**
 * Links come from bettergov.ph's data and the news feed, so only web pages,
 * calls, texts and e-mail are opened; anything else (file:, content:, other
 * apps' schemes) is ignored. Web pages open in a Custom Tab over the app
 * ([openInTab]), so Back returns here; calls, texts and e-mail go to their apps.
 */
private val openableSchemes = setOf("https", "http", "tel", "sms", "mailto")

fun Context.openUrl(url: String) {
    val uri = url.trim().toUri()
    when (uri.scheme?.lowercase()) {
        "https" -> openInTab(url, BandBlue)
        in openableSchemes -> viewUri(uri)
        else -> Unit
    }
}

/** Hands [uri] to whichever app handles it; quietly does nothing if none can. */
internal fun Context.viewUri(uri: Uri) {
    try {
        startActivity(Intent(Intent.ACTION_VIEW, uri))
    } catch (_: ActivityNotFoundException) {
        // No app handles it; nothing sensible to fall back to.
    } catch (_: SecurityException) {
        // The handling app refused; same.
    }
}
