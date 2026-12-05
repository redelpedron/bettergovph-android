package io.github.redelpedron.bettergovlite.data

import android.content.Context
import kotlinx.serialization.Serializable

/**
 * bettergov.ph's "Most requested this week" list from its home page. The site
 * keeps it in code as an editorial pick (no live counts behind it), so the
 * app bundles it unchanged with the date it was copied, [Trending.asOf], and
 * shows that date instead of "updated today".
 */
object Trending {
    const val ASSET = "bettergov/home/trending.json"

    fun parse(text: String): Data = lenientJson.decodeFromString(text)

    fun load(context: Context): Data = parse(context.assets.open(ASSET).bufferedReader().use { it.readText() })

    @Serializable
    data class Data(
        val asOf: String,
        val featured: Featured,
        val cards: List<Card> = emptyList(),
        val also: List<Also> = emptyList(),
    )

    @Serializable
    data class Featured(
        val guide: String? = null,
        val flag: String,
        val agency: String,
        val meta: String,
        val title: String,
        val lede: String,
        val facts: List<String> = emptyList(),
        val imageAlt: String? = null,
    )

    @Serializable
    data class Card(
        val guide: String? = null,
        val agency: String,
        val title: String,
        val lede: String,
        val time: String? = null,
        val cost: String? = null,
    )

    @Serializable
    data class Also(val agency: String, val title: String, val guide: String? = null)
}

/** A holiday with its parsed date, for lists of upcoming days off. */
data class DatedHoliday(val holiday: Holiday, val date: java.time.LocalDate)

/** The next [count] days off on or after [today], across all bundled years. */
fun Holidays.upcoming(file: HolidayFile, today: java.time.LocalDate, count: Int): List<DatedHoliday> =
    file.years.flatMap { it.holidays }.filter(::isDayOff)
        .map { DatedHoliday(it, java.time.LocalDate.parse(it.date)) }
        .filter { !it.date.isBefore(today) }
        .sortedBy { it.date }
        .take(count)
