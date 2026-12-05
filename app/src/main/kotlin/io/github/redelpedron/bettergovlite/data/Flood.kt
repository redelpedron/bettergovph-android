package io.github.redelpedron.bettergovlite.data

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject

/**
 * bettergov.ph/flood-control-projects: filters, statistics and contractors.
 *
 * The filter lists and the unfiltered totals are BetterGov.ph's lookup files
 * (src/data/flood_control/lookups), bundled unchanged at [Hotlines.SNAPSHOT],
 * exactly as the site ships them. Filtered numbers come from the live index,
 * computed the way the site does it.
 */
object Flood {
    const val DIR = "bettergov/flood_control"

    /** One value of a filterable field and how many projects have it. */
    @Serializable
    data class Count(val value: String, val count: Int, val regCode: String? = null)

    /** The six filters of the site, keyed by the index field each one filters. */
    enum class Field(val file: String, val label: String) {
        Year("InfraYear", "Year"),
        Region("Region", "Region"),
        Province("Province", "Province"),
        TypeOfWork("TypeofWork", "Type of work"),
        Deo("DistrictEngineeringOffice", "Engineering office"),
        District("LegislativeDistrict", "Legislative district"),
    }

    data class Filters(val values: Map<Field, String> = emptyMap()) {
        val active: Boolean get() = values.isNotEmpty()

        fun with(field: Field, value: String?): Filters {
            val next = values.toMutableMap()
            if (value.isNullOrBlank()) next.remove(field) else next[field] = value
            // As on the site: a new region clears the province.
            if (field == Field.Region) next.remove(Field.Province)
            return Filters(next)
        }

        /** The Meilisearch filter, built like the site's buildFilterString. */
        fun toFilter(extra: String? = null): String = buildList {
            add("type = \"flood_control\"")
            values[Field.Year]?.let { add("FundingYear = ${it.trim()}") }
            for (f in listOf(Field.Region, Field.Province, Field.TypeOfWork, Field.Deo, Field.District)) {
                values[f]?.let { add("${f.file} = ${quote(it.trim())}") }
            }
            extra?.let(::add)
        }.joinToString(" AND ")
    }

    @Serializable
    data class Summary(val totalProjects: Int, val totalCost: Double, val uniqueContractors: Int)

    data class Stats(
        val totalProjects: Int,
        val totalCost: Double,
        val uniqueContractors: Int,
        val byYear: List<Count>,
        val byRegion: List<Count>,
        val byType: List<Count>,
        val topContractors: List<Count>,
        /** How many projects the cost, contractors and charts were counted from. */
        val counted: Int = totalProjects,
    ) {
        /** True when the search matched more projects than were read for the sums. */
        val partial: Boolean get() = counted < totalProjects
    }

    data class Lookups(val lists: Map<Field, List<Count>>, val contractors: List<Count>, val summary: Summary) {
        /** Provinces of the chosen region (matched by regCode), or all of them. */
        fun options(field: Field, filters: Filters): List<Count> {
            val all = lists[field].orEmpty()
            if (field != Field.Province) return all
            val region = filters.values[Field.Region] ?: return all
            val code = lists[Field.Region].orEmpty().firstOrNull { it.value == region }?.regCode
            // As on the site: NCR cities mostly carry no regCode, so NCR lists those too.
            return if (region == "National Capital Region") {
                all.filter { it.regCode == "13" } + all.filter { it.regCode == null }
            } else {
                all.filter { it.regCode == code }
            }
        }

        /** The site's charts with no filter: from the lookups. */
        val defaultStats: Stats
            get() = Stats(
                totalProjects = summary.totalProjects,
                totalCost = summary.totalCost,
                uniqueContractors = summary.uniqueContractors,
                byYear = lists[Field.Year].orEmpty().sortedBy { it.value },
                byRegion = lists[Field.Region].orEmpty().sortedByDescending { it.count }.take(10),
                byType = lists[Field.TypeOfWork].orEmpty().sortedByDescending { it.count }.take(10),
                topContractors = contractors.sortedByDescending { it.count }.take(10),
            )
    }

    private val json = Json { ignoreUnknownKeys = true }

    fun parseLookups(read: (String) -> String): Lookups {
        fun list(file: String): List<Count> {
            val root = json.parseToJsonElement(read("${file}_with_counts.json")).jsonObject
            return root.values.first().jsonArray.map { json.decodeFromJsonElement(Count.serializer(), it) }
        }
        return Lookups(
            lists = Field.entries.associateWith { list(it.file) },
            contractors = list("Contractor"),
            summary = json.decodeFromString(read("Projects_Cost_UniqueContractors_Summary.json")),
        )
    }

    /** Just the overall totals, for the Home tab, without reading the large lists. */
    fun loadSummary(context: Context): Summary = json.decodeFromString(
        context.assets.open("$DIR/Projects_Cost_UniqueContractors_Summary.json").bufferedReader().use { it.readText() },
    )

    fun loadLookups(context: Context): Lookups =
        parseLookups { name -> context.assets.open("$DIR/$name").bufferedReader().use { it.readText() } }

    /** Fields the statistics need, so the large stats request stays small. */
    val statsAttributes = listOf("ContractCost", "Contractor", "Region", "TypeofWork", "InfraYear")

    /** Numbers and charts for a filtered result, as the site derives them from its hits. */
    fun aggregate(hits: List<JsonObject>, totalHits: Int): Stats {
        fun counts(key: String) = hits.mapNotNull { it.text(key) }.groupingBy { it }.eachCount()
            .map { (v, c) -> Count(v, c) }
        return Stats(
            totalProjects = totalHits,
            totalCost = hits.sumOf { cost(it) ?: 0.0 },
            uniqueContractors = hits.mapNotNull { it.text("Contractor") }.toSet().size,
            byYear = counts("InfraYear").sortedBy { it.value },
            byRegion = counts("Region").sortedByDescending { it.count }.take(10),
            byType = counts("TypeofWork").sortedByDescending { it.count }.take(10),
            topContractors = counts("Contractor").sortedByDescending { it.count }.take(10),
            counted = hits.size,
        )
    }

    /** Contractors of a filtered result with project counts and total cost, most projects first. */
    fun contractorTotals(hits: List<JsonObject>): List<Pair<Count, Double>> =
        hits.filter { it.text("Contractor") != null }.groupBy { it.text("Contractor")!! }
            .map { (name, list) -> Count(name, list.size) to list.sumOf { cost(it) ?: 0.0 } }
            .sortedByDescending { it.first.count }

    /** The site's contractor slug: lowercase, symbols dropped, spaces to hyphens. */
    fun slug(name: String): String =
        name.lowercase().replace(Regex("[^a-z0-9\\s-]"), "").replace(Regex("\\s+"), "-").replace(Regex("-+"), "-").trim()

    fun cost(hit: JsonObject): Double? =
        (hit["ContractCost"] as? JsonPrimitive)?.let { it.doubleOrNull ?: it.content.toDoubleOrNull() }

    private fun JsonObject.text(key: String): String? =
        (this[key] as? JsonPrimitive)?.content?.trim()?.takeIf { it.isNotEmpty() && it != "null" }

    internal fun quote(value: String) = "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"") + "\""
}
