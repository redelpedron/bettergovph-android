package io.github.redelpedron.bettergovlite.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject

/**
 * BetterGov.PH Public Audits (audits.bettergov.ph, github.com/bettergovph/audits):
 * Commission on Audit annual financial reports of local governments
 * (CY 2002–2025) and national departments (CY 1997–2025).
 *
 * The site's code is MIT; its figures come from COA's annual financial
 * reports (public documents, as the project states) with PSA PSGC codes and
 * census populations. Local governments are read from its documented REST
 * API (/api/v1); national departments from the JSON files its own pages load
 * (/data/nga/…), which have no API yet. Both are kept on the phone the way
 * special sections are (docs/DESIGN.md), so a moved or removed file shows the
 * last copy instead of breaking the screen.
 */
object Audits {
    const val SITE = "https://audits.bettergov.ph"
    const val API = "$SITE/api/v1"
    const val ASSETS = "https://audits-assets.bettergov.ph"
    const val NGA_DEPARTMENTS = "$SITE/data/nga/departments.json"

    fun ngaDepartmentUrl(slug: String) = "$SITE/data/nga/departments/$slug.json"

    fun lguPage(slug: String, year: Int? = null) = "$SITE/lgu/$slug" + (year?.let { "?fy=$it" } ?: "")

    fun ngaPage(slug: String, year: Int? = null) = "$SITE/nga/departments/$slug" + (year?.let { "?fy=$it" } ?: "")

    /** The COA report a figure was read from, opened at its page when the viewer supports it. */
    fun lguPdf(file: String, page: Int?) = "$ASSETS/pdfs/lgu/$file" + (page?.let { "#page=$it" } ?: "")

    /** The local government types the API filters by, in the site's order. */
    val LGU_TYPES = listOf("province", "city", "municipality")

    /** COA's opinions, best to worst, then the cases with no opinion. */
    val OPINIONS = listOf("Unmodified", "Qualified", "Adverse", "Disclaimer", "Not Audited")

    enum class Tone { Clean, Caution, Bad, None }

    /** How an opinion reads: a clean opinion, one with exceptions, or a failing one. */
    fun tone(opinion: String?): Tone = when (opinion) {
        "Unmodified" -> Tone.Clean
        "Qualified" -> Tone.Caution
        "Adverse", "Disclaimer" -> Tone.Bad
        else -> Tone.None
    }

    // --- Local governments: GET /api/v1/overview, /lgus, /lgus/{slug} ---

    /** The nationwide figures the hub shows; read from /api/v1/overview, which carries much more. */
    data class Overview(
        val latestYear: Int,
        val entityCount: Int,
        val opinions: OpinionCount?,
        val assets: Double?,
        val revenue: Double?,
        val totalFindings: Int?,
    )

    /** One year's count of local governments by audit opinion. */
    data class OpinionCount(val year: Int, val total: Int, val byOpinion: Map<String, Int>)

    fun parseOverview(text: String): Overview {
        val data = lenientJson.parseToJsonElement(text).jsonObject["data"] as? JsonObject ?: throw ApiException(ApiError.Parse)
        val latest = data.int("latestYear") ?: throw ApiException(ApiError.Parse)
        val opinions = (data["opinionsByYear"] as? JsonArray).orEmpty().filterIsInstance<JsonObject>()
            .lastOrNull { it.int("year") == latest }
            ?.let { o -> OpinionCount(latest, o.int("total") ?: 0, OPINIONS.associateWith { o.int(it) ?: 0 }) }
        val national = (data["nationalByYear"] as? JsonArray).orEmpty().filterIsInstance<JsonObject>()
            .lastOrNull { it.int("year") == latest }?.get("all") as? JsonObject
        return Overview(
            latestYear = latest,
            entityCount = data.int("entityCount") ?: 0,
            opinions = opinions,
            assets = national?.double("assets"),
            revenue = national?.double("revenue"),
            totalFindings = (data["findingsSummary"] as? JsonObject)?.int("totalFindings"),
        )
    }

    @Serializable
    data class Lgu(
        val slug: String,
        val type: String = "",
        val name: String = "",
        val province: String? = null,
        val region: String = "",
        @SerialName("income_class") val incomeClass: String? = null,
        @SerialName("population_ref") val population: Long? = null,
        @SerialName("latest_year") val latestYear: Int? = null,
        @SerialName("latest_assets_php") val latestAssets: Double? = null,
        @SerialName("latest_revenue_php") val latestRevenue: Double? = null,
        @SerialName("latest_opinion") val latestOpinion: String? = null,
        @SerialName("latest_findings_count") val latestFindings: Int = 0,
        @SerialName("years_reported") val yearsReported: Int = 0,
    )

    data class LguPage(val items: List<Lgu>, val total: Int)

    fun parseLgus(text: String): LguPage {
        val e = lenientJson.decodeFromString<Budget.Envelope<List<Lgu>>>(text)
        return LguPage(e.data, e.meta?.scalar("total")?.toIntOrNull() ?: e.data.size)
    }

    @Serializable
    data class Finding(
        @SerialName("cat") val category: String? = null,
        val text: String = "",
        @SerialName("amt") val amount: Double? = null,
        @SerialName("pg") val page: Int? = null,
    )

    @Serializable
    data class Opinion(
        val fy: Int,
        val opinion: String = "",
        val rawOpinion: String? = null,
        val sourceFile: String? = null,
        val sourcePage: Int? = null,
        val findings: List<Finding> = emptyList(),
    )

    @Serializable
    data class Profile(
        val slug: String,
        val type: String = "",
        val name: String = "",
        val province: String? = null,
        val region: String = "",
        val psgc: String? = null,
        val incomeClass: String? = null,
        val cityClass: String? = null,
        val pop2015: Long? = null,
        val pop2020: Long? = null,
        val pop2024: Long? = null,
    )

    /** One year's figures from the timeline, for the trend bars. */
    @Serializable
    data class YearFigures(
        val fy: Int,
        val submitted: Int = 1,
        val assets: Double? = null,
        val liabilities: Double? = null,
        val revenue: Double? = null,
        val expenses: Double? = null,
        val surplus: Double? = null,
    )

    /** A local government's file for one year ([year]), with its opinions and findings for every year. */
    data class LguDossier(
        val profile: Profile,
        val year: Int,
        val years: List<Int>,
        val standard: String?,
        val submitted: Boolean,
        val assets: Double?,
        val liabilities: Double?,
        val equity: Double?,
        val revenue: Double?,
        val expenses: Double?,
        val surplus: Double?,
        val cashEnd: Double?,
        val assetsChange: Double?,
        val revenueChange: Double?,
        val population: Long?,
        val revenuePerCapita: Double?,
        val debtToAssets: Double?,
        val sourceFile: String?,
        val sourcePage: Int?,
        val timeline: List<YearFigures>,
        val opinions: List<Opinion>,
    ) {
        val opinion: Opinion? get() = opinions.firstOrNull { it.fy == year }
    }

    fun parseLgu(text: String): LguDossier {
        val root = lenientJson.parseToJsonElement(text).jsonObject
        val meta = root["meta"] as? JsonObject ?: throw ApiException(ApiError.Parse)
        val data = root["data"] as? JsonObject ?: throw ApiException(ApiError.Parse)
        val statement = data["reconstructed_statement"] as? JsonObject ?: throw ApiException(ApiError.Parse)
        val position = statement["statement_of_financial_position"] as? JsonObject
        val performance = statement["statement_of_financial_performance"] as? JsonObject
        val cash = statement["statement_of_cash_flows"] as? JsonObject
        val perCapita = data["per_capita_metrics"] as? JsonObject
        return LguDossier(
            profile = lenientJson.decodeFromJsonElement(Profile.serializer(), data["profile"] ?: throw ApiException(ApiError.Parse)),
            year = statement.int("fiscal_year") ?: meta.int("inspected_year") ?: throw ApiException(ApiError.Parse),
            years = (meta["years_available"] as? JsonArray).orEmpty().mapNotNull { (it as? JsonPrimitive)?.intOrNull },
            standard = statement.string("accounting_standard"),
            submitted = (statement["has_submitted_fs"] as? JsonPrimitive)?.content != "false",
            assets = position?.double("assets_php"),
            liabilities = position?.double("liabilities_php"),
            equity = position?.double("equity_php"),
            revenue = performance?.double("revenue_php"),
            expenses = performance?.double("expenses_php"),
            surplus = performance?.double("surplus_deficit_php"),
            cashEnd = cash?.double("cash_ending_php"),
            assetsChange = position?.double("assets_yoy_pct"),
            revenueChange = performance?.double("revenue_yoy_pct"),
            population = perCapita?.double("reference_population")?.toLong(),
            revenuePerCapita = perCapita?.double("revenue_per_capita_php"),
            debtToAssets = perCapita?.double("debt_to_assets_pct"),
            sourceFile = meta.string("source_file"),
            sourcePage = meta.int("source_page"),
            timeline = data["timeline_financials"]?.let { lenientJson.decodeFromJsonElement(ListSerializer(YearFigures.serializer()), it) }.orEmpty(),
            opinions = data["audit_opinions"]?.let { lenientJson.decodeFromJsonElement(ListSerializer(Opinion.serializer()), it) }.orEmpty(),
        )
    }

    // --- National departments: /data/nga/departments.json and /data/nga/departments/{slug}.json ---

    @Serializable
    data class Department(
        val slug: String,
        val code: String? = null,
        val name: String = "",
        val category: String? = null,
        val isActive: Boolean = true,
        val latestYear: Int? = null,
        val agencyCount: Int = 0,
        val latestAssets: Double? = null,
        val latestDisallowances: Double? = null,
        val latestOpinions: Map<String, Int> = emptyMap(),
        val latestFindingsCount: Int = 0,
    )

    @Serializable
    private data class DepartmentList(val departments: List<Department> = emptyList())

    fun parseDepartments(text: String): List<Department> =
        lenientJson.decodeFromString<DepartmentList>(text).departments.ifEmpty { throw ApiException(ApiError.Parse) }

    @Serializable
    data class DepartmentMeta(
        val slug: String,
        val code: String? = null,
        val name: String = "",
        val availableYears: List<Int> = emptyList(),
    )

    /** A department's totals for one year, summed over its agencies. */
    @Serializable
    data class DepartmentYear(
        val year: Int,
        val agencyCount: Int = 0,
        val assets: Double? = null,
        val liabilities: Double? = null,
        val netAssets: Double? = null,
        val revenue: Double? = null,
        val expenses: Double? = null,
        val surplusDeficit: Double? = null,
        val allotments: Double? = null,
        val obligations: Double? = null,
        val disbursements: Double? = null,
        val obligationRatePct: Double? = null,
        val disbursementRatePct: Double? = null,
        val disallowances: Double? = null,
        val opinions: Map<String, Int> = emptyMap(),
        val findingsCount: Int = 0,
    )

    @Serializable
    data class AgencyOpinion(
        val agencyName: String = "",
        val acronym: String? = null,
        val opinion: String = "",
        val reasonsText: String? = null,
        val sourcePage: Int? = null,
    )

    @Serializable
    data class DepartmentFinding(
        val agencyName: String? = null,
        val categoryTitle: String? = null,
        val projectOrFund: String? = null,
        val observation: String? = null,
        val recommendation: String? = null,
        val amount: Double? = null,
        val sourcePage: Int? = null,
    )

    @Serializable
    data class DepartmentFile(
        val meta: DepartmentMeta,
        val history: List<DepartmentYear> = emptyList(),
        val opinionsByYear: Map<String, List<AgencyOpinion>> = emptyMap(),
        val findingsByYear: Map<String, List<DepartmentFinding>> = emptyMap(),
    ) {
        fun year(y: Int): DepartmentYear? = history.firstOrNull { it.year == y }
        fun opinions(y: Int): List<AgencyOpinion> = opinionsByYear[y.toString()].orEmpty()
        fun findings(y: Int): List<DepartmentFinding> = findingsByYear[y.toString()].orEmpty()

        /** Years with figures, newest first. */
        val years: List<Int> get() = (meta.availableYears.ifEmpty { history.map { it.year } }).sortedDescending()
    }

    fun parseDepartment(text: String): DepartmentFile = lenientJson.decodeFromString(text)

    // --- Finding text ---

    /**
     * A finding laid out for reading: the opening sentence, its lettered or
     * numbered parts as a list, and whether the text looks damaged.
     */
    data class FindingText(val lead: String, val items: List<Item>, val damaged: Boolean) {
        data class Item(val marker: String, val text: String)
    }

    private val LETTERS = ('a'..'h').map { it.toString() }
    private val ROMANS = listOf("i", "ii", "iii", "iv", "v", "vi", "vii", "viii")
    // "(a)", or "a)" / "a." after a space or colon; a run is only taken in order (a, b, c…).
    private val MARKER = Regex("""\(([a-h]|i{1,3}|iv|vi{0,3})\)|(?<=^|[\s:;,])([a-h]|i{1,3}|iv|vi{0,3})[).](?=\s)""")

    private fun MatchResult.label() = groupValues[1].ifEmpty { groupValues[2] }

    // "P3.538 billion", "P10,164", "Php 1.2 million": COA's own peso signs, as ₱.
    private val PESO = Regex("""(?<![A-Za-z₱])(?:Php ?|PHP ?|P)(?=\d{1,3}(?:[,.]\d|\s*(?:million|billion|thousand)\b))""")

    // An amount whose number was lost: "of million", "totaling billion".
    private val LOST_NUMBER = Regex("""\b(?:of|to|totaling|totalling|amounting to|aggregating)\s+(?:million|billion)\b""")

    // A sentence that starts in the middle of a word: ". redit memos", ". on materials".
    // Abbreviations ("Vol. I. thus", "No. 2", "pp.") and single capitals don't count.
    private val LOWER_START = Regex("""(?<=[a-z0-9)%])(?<!\b(?i:[a-z]|e\.g|i\.e|vs|approx|par|pp|al|etc|cf|viz|esp|incl|resp|nos?|vol|sec|art|inc|co|rep|jr|sr|sq|bldgs?|brgy|govt|dept|mun|prov|est|ave|st|blk))\.\s+(?!(?:[a-h]|i{1,3}|iv|vi{0,3})[).]\s)[a-z]""")

    // A finding copied out of a list in the opinion keeps the list's "; and," at its end.
    private val LIST_TAIL = Regex("""\s*[;,]\s*(?:and|or)?\s*,?\s*$""")

    /**
     * Splits [raw] into a lead and its "(a) … (b) …" or "(i) … (ii) …" parts,
     * writes COA's "P" amounts with the peso sign, drops a repeated marker
     * ("(a) (a)"), and flags text that lost words when it was read from the
     * PDF. The words themselves are never changed or guessed.
     */
    fun formatFinding(raw: String): FindingText {
        var text = raw.replace(Regex("""\s+"""), " ").trim()
        text = text.replace(Regex("""(\((?:[a-h]|i{1,3}|iv|vi{0,3})\))(?:\s*\1)+"""), "$1")
        text = text.replace(PESO, "₱")
        text = text.replace(LIST_TAIL, ".")
        val damaged = LOST_NUMBER.containsMatchIn(text) || LOWER_START.containsMatchIn(text)
        val markers = MARKER.findAll(text).filter { m ->
            // A marker opens a part only at a clause boundary, not inside "Section 6(a)".
            val before = text.substring(0, m.range.first).trimEnd()
            before.isEmpty() || before.last() in ":;,." || before.endsWith(" and") || before.endsWith(" or") ||
                before.endsWith(" to") || before.endsWith(" including") || before.endsWith(" due to")
        }.toList()
        val series = series(markers, LETTERS) ?: series(markers, ROMANS)
        if (series == null) return FindingText(text, emptyList(), damaged)
        val lead = text.substring(0, series.first().range.first).trim()
        val items = series.mapIndexed { i, m ->
            val end = if (i + 1 < series.size) series[i + 1].range.first else text.length
            FindingText.Item("(" + m.label() + ")", tidyItem(text.substring(m.range.last + 1, end)))
        }.filter { it.text.isNotEmpty() }
        if (items.size < 2) return FindingText(text, emptyList(), damaged)
        return FindingText(lead, items, damaged)
    }

    /** The longest run of markers in [order] starting at its first one: (a)(b)(c)… or (i)(ii)…. */
    private fun series(markers: List<MatchResult>, order: List<String>): List<MatchResult>? {
        val out = mutableListOf<MatchResult>()
        for (m in markers) {
            if (out.size < order.size && m.label() == order[out.size]) out += m
        }
        return out.takeIf { it.size >= 2 }
    }

    private fun tidyItem(s: String): String {
        var t = s.trim()
        t = t.replace(Regex("""(?:[;,]\s*)?(?:\band|\bor)?\s*[;,]?\s*$"""), "").trim()
        return t.replaceFirstChar { it.uppercase() }
    }

    // --- Display ---

    /** "₱4.89T", "−₱643M", "—" for a missing figure. */
    fun peso(v: Double?): String = Budget.pesoShort(v)

    /** "+12.3%", "−4.0%"; null for a missing change. */
    fun change(pct: Double?): String? = pct?.let {
        (if (it < 0) "−" else "+") + String.format(java.util.Locale.US, "%.1f%%", kotlin.math.abs(it))
    }

    /** "City", "Municipality", "Province". */
    fun typeLabel(type: String): String = type.replaceFirstChar { it.uppercase() }

    /** "Cebu · Region VII"-style place line: province (when any) and region code. */
    fun place(province: String?, region: String): String =
        listOfNotNull(province?.takeIf { it.isNotBlank() }, region.takeIf { it.isNotBlank() }).joinToString(" · ")

    private fun JsonObject.int(key: String): Int? = (this[key] as? JsonPrimitive)?.let { it.intOrNull ?: it.doubleOrNull?.toInt() }

    private fun JsonObject.double(key: String): Double? = (this[key] as? JsonPrimitive)?.doubleOrNull

}
