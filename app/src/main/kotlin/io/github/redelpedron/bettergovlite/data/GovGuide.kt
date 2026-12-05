package io.github.redelpedron.bettergovlite.data

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer

/**
 * bettergov.ph/government/overview and /government/salary-grade, from the
 * copies in assets/bettergov/government: overview.json is exported unchanged
 * by tools/government2json.mjs; the two salary files are the site's own
 * JSON, copied as they are.
 */
object GovGuide {
    const val DIR = "bettergov/government"

    @Serializable data class Branch(val number: String, val title: String, val summary: String, val basis: String, val href: String, val action: String)
    @Serializable data class Commission(val acronym: String, val name: String, val href: String)
    @Serializable data class Count(val value: String, val label: String)
    @Serializable data class Link(val label: String, val url: String)

    @Serializable
    data class Overview(
        val title: String,
        val lede: String,
        val structure: List<String>,
        val branches: List<Branch>,
        val commissionsIntro: String,
        val commissions: List<Commission>,
        val localIntro: String,
        val localMeta: String,
        val localCounts: List<Count>,
        val sourcesMeta: String,
        val sources: String,
        val sourceLinks: List<Link>,
    )

    @Serializable data class SalaryRow(val grade: Int, val steps: List<Long?>, val average: Long)

    /** One salary grade with the site's example positions for it. */
    data class Grade(val grade: Int, val steps: List<Long?>, val average: Long, val examples: String?) {
        val low: Long? get() = steps.filterNotNull().minOrNull()
        val high: Long? get() = steps.filterNotNull().maxOrNull()
    }

    data class Data(val overview: Overview, val grades: List<Grade>) {
        val highest: Long get() = grades.mapNotNull { it.high }.max()
        val lowest: Long get() = grades.mapNotNull { it.low }.min()
    }

    /** Which directory section a branch's or commission's link on the site goes to. */
    fun sectionFor(href: String): String? = when {
        href.startsWith("/government/executive") -> "executive"
        href.startsWith("/government/legislative") -> "congress"
        href.startsWith("/government/judicial") -> "courts"
        href.startsWith("/government/constitutional") -> "constitutional"
        href.startsWith("/government/local") -> "lgu"
        href.startsWith("/government/departments") -> "departments"
        href.startsWith("/government/diplomatic") -> "diplomatic"
        else -> null
    }

    fun parse(overview: String, schedule: String, positions: String): Data {
        val o = lenientJson.decodeFromString(Overview.serializer(), overview)
        val rows = lenientJson.decodeFromString(ListSerializer(SalaryRow.serializer()), schedule)
        val examples = lenientJson.decodeFromString(MapSerializer(String.serializer(), String.serializer()), positions)
        return Data(o, rows.sortedByDescending { it.grade }.map { Grade(it.grade, it.steps, it.average, examples[it.grade.toString()]) })
    }

    fun load(context: Context): Data {
        fun read(name: String) = context.assets.open("$DIR/$name").bufferedReader().use { it.readText() }
        return parse(read("overview.json"), read("salary-schedule.json"), read("plantilla-positions.json"))
    }
}
