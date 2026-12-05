package io.github.redelpedron.bettergovlite.ui.common

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.staticCompositionLocalOf

/*
 * One back rule for the whole app (docs/DESIGN.md, "Back"): a page opened
 * from another page is a sub-page. The phone's Back and the header's back
 * arrow both go up one level, through the same BackHandler chain, so they
 * never disagree.
 */

/** The sub-pages open right now; the header shows its back arrow while there is any. */
@Stable
class SubPages {
    private val open = mutableStateListOf<Any>()

    /** True while at least one sub-page is showing. */
    val any: Boolean get() = open.isNotEmpty()

    internal fun add(token: Any) = open.add(token)

    internal fun remove(token: Any) = open.remove(token)
}

/** Provided once at the root of the UI. */
val LocalSubPages = staticCompositionLocalOf { SubPages() }

/**
 * Marks the calling composable as a sub-page: Back (the gesture, or the
 * header arrow) runs [onBack] while [enabled].
 */
@Composable
fun SubPageBack(enabled: Boolean = true, onBack: () -> Unit) {
    BackHandler(enabled, onBack)
    if (enabled) {
        val pages = LocalSubPages.current
        DisposableEffect(pages) {
            val token = Any()
            pages.add(token)
            onDispose { pages.remove(token) }
        }
    }
}
