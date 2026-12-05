package io.github.redelpedron.bettergovlite.ui.common

import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.redelpedron.bettergovlite.R
import io.github.redelpedron.bettergovlite.data.SavedItem
import io.github.redelpedron.bettergovlite.data.SavedItems

/** The starred items, provided once at the root; absent in previews and tests. */
val LocalSaved = staticCompositionLocalOf<SavedItems?> { null }

/** Whether [item] is starred, following changes. */
@Composable
fun isSaved(item: SavedItem): Boolean {
    val saved = LocalSaved.current ?: return false
    val items by saved.items.collectAsStateWithLifecycle()
    return items.any { it.key == item.key }
}

/** A star button for a list row. */
@Composable
fun SaveButton(item: SavedItem, modifier: Modifier = Modifier) {
    val saved = LocalSaved.current ?: return
    val on = isSaved(item)
    IconButton(onClick = { saved.toggle(item) }, modifier) {
        Icon(
            painterResource(if (on) R.drawable.ic_star else R.drawable.ic_star_outline),
            stringResource(if (on) R.string.saved_remove else R.string.saved_add, item.title),
            tint = if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** A Save pill for a page's band. */
@Composable
fun SavePill(item: SavedItem) {
    val saved = LocalSaved.current ?: return
    val on = isSaved(item)
    Pill(
        stringResource(if (on) R.string.saved_on else R.string.saved_off),
        selected = on,
        icon = if (on) R.drawable.ic_star else R.drawable.ic_star_outline,
    ) { saved.toggle(item) }
}
