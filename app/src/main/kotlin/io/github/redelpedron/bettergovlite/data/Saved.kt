package io.github.redelpedron.bettergovlite.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer

/** Something the person starred: a hotline, an office or official, or a guide. */
@Serializable
data class SavedItem(
    val kind: Kind,
    val id: String,
    val title: String,
    val subtitle: String? = null,
    /** For a hotline: the tel: or sms: link its first number opens. */
    val uri: String? = null,
) {
    enum class Kind { Hotline, Office, Guide }

    val key: String get() = kind.name + ":" + id

    companion object {
        fun hotline(h: Hotline): SavedItem {
            val number = h.numbers.firstOrNull()
            return SavedItem(Kind.Hotline, h.name, h.name, number, number?.let(Hotlines::action)?.uri)
        }

        fun office(r: OfflineDirectory.Record) = SavedItem(Kind.Office, r.id, r.title, r.subtitle)

        fun guide(g: Guide) = SavedItem(Kind.Guide, g.id, g.title, g.agency.ifEmpty { null })
    }
}

/**
 * Starred items, kept on the phone only (SharedPreferences, as JSON), newest
 * first. Home lists them with one-tap call; launcher shortcuts follow them.
 */
class SavedItems(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("saved", Context.MODE_PRIVATE)
    private val _items = MutableStateFlow(decode(prefs.getString(KEY, null)))
    val items: StateFlow<List<SavedItem>> = _items.asStateFlow()

    /** Listeners told after every change, such as the launcher shortcuts. */
    var onChange: ((List<SavedItem>) -> Unit)? = null

    fun toggle(item: SavedItem) {
        val now = toggled(_items.value, item)
        _items.value = now
        prefs.edit().putString(KEY, encode(now)).apply()
        onChange?.invoke(now)
    }

    companion object {
        private const val KEY = "items"
        private val serializer = ListSerializer(SavedItem.serializer())

        fun toggled(list: List<SavedItem>, item: SavedItem): List<SavedItem> =
            if (list.any { it.key == item.key }) list.filterNot { it.key == item.key } else listOf(item) + list

        fun encode(list: List<SavedItem>): String = lenientJson.encodeToString(serializer, list)

        /** The kept list; anything unreadable counts as nothing saved. */
        fun decode(text: String?): List<SavedItem> =
            text?.let { runCatching { lenientJson.decodeFromString(serializer, it) }.getOrNull() }.orEmpty()
    }
}
