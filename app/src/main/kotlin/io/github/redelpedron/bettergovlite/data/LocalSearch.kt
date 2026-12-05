package io.github.redelpedron.bettergovlite.data

/**
 * Search over the data built into the app (hotlines, the government
 * directory, guides, holidays), so search answers instantly and offline.
 * Every word typed must appear somewhere in an item; matches in the title
 * rank first. Pure, so it is tested on the JVM.
 */
class LocalSearch(
    hotlines: List<Hotlines.Entry>,
    directory: List<OfflineDirectory.Section>,
    guides: List<Guide>,
    holidays: HolidayFile,
) {
    /** What a hit opens. */
    sealed interface Target {
        data class Hotline(val entry: Hotlines.Entry) : Target
        data class Record(val id: String) : Target
        data class Guide(val id: String) : Target
        data class Holiday(val date: String) : Target
    }

    enum class Kind { Hotline, Office, Guide, Holiday }

    data class Hit(val kind: Kind, val title: String, val subtitle: String?, val target: Target)

    data class Results(val query: String, val hits: Map<Kind, List<Hit>>) {
        val isEmpty: Boolean get() = hits.values.all { it.isEmpty() }
    }

    private class Item(val hit: Hit, val title: String, val text: String)

    private val items: Map<Kind, List<Item>> = mapOf(
        Kind.Hotline to hotlines.map { e ->
            val h = e.hotline
            Item(
                Hit(Kind.Hotline, h.name, h.numbers.joinToString(" · ").ifEmpty { null }, Target.Hotline(e)),
                h.name.lowercase(),
                listOf(h.name, h.description.orEmpty(), e.group.label, h.numbers.joinToString(" ")).joinToString("\n").lowercase(),
            )
        },
        Kind.Office to directory.flatMap { s ->
            s.records.map { r ->
                Item(
                    Hit(Kind.Office, r.title, listOfNotNull(s.label, r.subtitle).joinToString(" · ").ifEmpty { null }, Target.Record(r.id)),
                    r.title.lowercase(),
                    r.searchText + "\n" + s.label.lowercase(),
                )
            }
        },
        Kind.Guide to guides.map { g ->
            Item(
                Hit(Kind.Guide, g.title, listOf(g.agency, g.cat).filter { it.isNotEmpty() }.joinToString(" · ").ifEmpty { null }, Target.Guide(g.id)),
                g.title.lowercase(),
                listOf(g.title, g.agency, g.cat, g.lede).joinToString("\n").lowercase(),
            )
        },
        Kind.Holiday to holidays.years.flatMap { y ->
            y.holidays.map { h ->
                val type = holidays.typeLabels[h.type] ?: h.type
                Item(
                    Hit(Kind.Holiday, h.name, h.date + " · " + type, Target.Holiday(h.date)),
                    h.name.lowercase(),
                    listOf(h.name, h.date, type, h.note.orEmpty()).joinToString("\n").lowercase(),
                )
            }
        },
    )

    /** Hits for [query], at most [limit] of each kind; nothing for fewer than 2 characters. */
    fun search(query: String, limit: Int = 8): Results {
        val words = query.trim().lowercase().split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (words.joinToString("").length < 2) return Results(query, emptyMap())
        val hits = items.mapValues { (_, list) ->
            list.asSequence()
                .filter { item -> words.all { it in item.text } }
                // Title matches first, then titles that start with the first word.
                .sortedWith(
                    compareByDescending<Item> { item -> words.all { it in item.title } }
                        .thenByDescending { it.title.startsWith(words.first()) },
                )
                .take(limit)
                .map { it.hit }
                .toList()
        }
        return Results(query, hits)
    }
}
