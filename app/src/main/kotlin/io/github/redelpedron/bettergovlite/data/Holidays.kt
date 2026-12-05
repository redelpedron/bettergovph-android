package io.github.redelpedron.bettergovlite.data

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Philippine holidays from bettergov.ph/philippines/holidays, bundled so they
 * work offline. assets/bettergov/holidays.json is the data in BetterGov.ph's
 * src/data/holidays.ts (same commit as [Hotlines.SNAPSHOT]) exported to JSON
 * unchanged: years, holidays, pay rules and type labels.
 */
object Holidays {
    const val ASSET = "bettergov/holidays.json"

    private val json = Json { ignoreUnknownKeys = true }

    fun parse(text: String): HolidayFile = json.decodeFromString(text)

    fun load(context: Context): HolidayFile =
        parse(context.assets.open(ASSET).bufferedReader().use { it.readText() })

    /** Days off only, as the site lists them; "special working" days are not. */
    fun isDayOff(h: Holiday) = h.type != "special-working"

    /** The next day off on or after [today], with its date. */
    fun next(file: HolidayFile, today: java.time.LocalDate): Pair<Holiday, java.time.LocalDate>? =
        file.years.flatMap { it.holidays }.filter(::isDayOff)
            .map { it to java.time.LocalDate.parse(it.date) }
            .filter { !it.second.isBefore(today) }
            .minByOrNull { it.second }
}

@Serializable
data class HolidayFile(
    val verifiedOn: String,
    val years: List<HolidayYear>,
    val pay: Map<String, String> = emptyMap(),
    val typeLabels: Map<String, String> = emptyMap(),
)

@Serializable
data class HolidayYear(
    val year: Int,
    val note: String? = null,
    val holidays: List<Holiday>,
    val sources: List<Source> = emptyList(),
)

@Serializable
data class Holiday(
    val date: String,
    val name: String,
    val type: String,
    val basis: String = "",
    val note: String? = null,
)

@Serializable
data class Source(val label: String, val url: String)
