package io.github.redelpedron.bettergovlite

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.net.toUri
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import io.github.redelpedron.bettergovlite.data.SavedItem

/**
 * Where a launcher shortcut or the Quick Settings tile opens the app. The
 * name travels as the [EXTRA] of the intent that starts [MainActivity].
 */
enum class OpenAt { Hotlines, Search, Holidays;

    companion object {
        const val EXTRA = "io.github.redelpedron.bettergovlite.OPEN_AT"

        fun from(intent: Intent?): OpenAt? = intent?.getStringExtra(EXTRA)?.let { s -> entries.firstOrNull { it.name == s } }

        fun intent(context: Context, at: OpenAt): Intent =
            Intent(context, MainActivity::class.java)
                .setAction(Intent.ACTION_VIEW)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                .putExtra(EXTRA, at.name)
    }
}

/**
 * The app's launcher shortcuts (long-press the icon): call 911, up to two
 * starred hotlines, then Hotlines, Search and Holidays. Published from the
 * app, since static shortcuts can't follow the debug build's package name.
 */
object Shortcuts {
    private const val SAVED_MAX = 2

    fun update(context: Context, saved: List<SavedItem>) {
        val app = context.applicationContext
        val dialable = saved.filter { it.kind == SavedItem.Kind.Hotline && it.uri != null }.take(SAVED_MAX)
        val list = buildList {
            add(
                shortcut(app, "call-911", app.getString(R.string.shortcut_call_911), R.drawable.ic_shortcut_call, dial("tel:911".toUri())),
            )
            dialable.forEach { item ->
                val uri = item.uri.orEmpty().toUri()
                add(shortcut(app, "saved-" + item.id, item.title, R.drawable.ic_shortcut_hotlines, dial(uri)))
            }
            add(shortcut(app, "hotlines", app.getString(R.string.tab_hotlines), R.drawable.ic_shortcut_hotlines, OpenAt.intent(app, OpenAt.Hotlines)))
            add(shortcut(app, "search", app.getString(R.string.tab_search), R.drawable.ic_shortcut_search, OpenAt.intent(app, OpenAt.Search)))
            add(shortcut(app, "holidays", app.getString(R.string.menu_holidays), R.drawable.ic_shortcut_event, OpenAt.intent(app, OpenAt.Holidays)))
        }.take(ShortcutManagerCompat.getMaxShortcutCountPerActivity(app).coerceAtLeast(1))
        // The launcher may refuse when updates come too often; the next change tries again.
        try {
            ShortcutManagerCompat.setDynamicShortcuts(app, list)
        } catch (_: IllegalStateException) {
        }
    }

    /** Opens the dialer (or messages, for text lines) with the number filled in; the person presses call. */
    private fun dial(uri: Uri): Intent =
        Intent(if (uri.scheme == "sms") Intent.ACTION_SENDTO else Intent.ACTION_DIAL, uri)

    private fun shortcut(context: Context, id: String, label: String, icon: Int, intent: Intent): ShortcutInfoCompat =
        ShortcutInfoCompat.Builder(context, id)
            .setShortLabel(label.take(25))
            .setLongLabel(label)
            .setIcon(IconCompat.createWithResource(context, icon))
            .setIntent(intent)
            .build()
}
