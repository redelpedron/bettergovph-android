package io.github.redelpedron.bettergovlite.data

import android.content.Context

/**
 * The last few searches, kept on the phone only, newest first, so a repeat
 * search is one tap. Cleared from the search page.
 */
class RecentSearches(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("search", Context.MODE_PRIVATE)

    fun load(): List<String> = prefs.getString(KEY, null).orEmpty().split('\n').filter { it.isNotBlank() }

    fun add(query: String): List<String> = with(load(), query).also(::save)

    fun clear() = prefs.edit().remove(KEY).apply()

    private fun save(list: List<String>) = prefs.edit().putString(KEY, list.joinToString("\n")).apply()

    companion object {
        private const val KEY = "recent"
        const val MAX = 8

        /** [list] with [query] first, without repeats (case ignored), at most [MAX]; short queries are not kept. */
        fun with(list: List<String>, query: String): List<String> {
            val q = query.trim().replace(Regex("\\s+"), " ")
            if (q.length < 2) return list
            return (listOf(q) + list.filterNot { it.equals(q, ignoreCase = true) }).take(MAX)
        }
    }
}
