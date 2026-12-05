package io.github.redelpedron.bettergovlite.data

import android.content.Context
import java.text.NumberFormat
import java.util.Locale
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * The People's Budget site (budget.bettergov.ph, bettergovph/ai-budget).
 *
 * Its API and datasets are CC BY 4.0, credited as "People's Budget Coalition ×
 * BetterGov.PH"; its own pages are CC BY-NC-ND 4.0. Display rules below
 * (labels, office names, the order of the parts of a line) follow the site's
 * code (MIT, see licenses/MIT-BetterGov-budget.txt).
 */
object Budget {
    const val SITE = "https://budget.bettergov.ph"
    const val API = "$SITE/api/v1"
    const val ASSETS = "https://budget-assets.bettergov.ph"
    const val CREDIT = "People's Budget Coalition × BetterGov.PH"

    // --- Where the 2027 budget is (src/lib/budget-stage.ts, exported by tools/budgetstages2json.mjs) ---

    @Serializable
    data class Stage(
        val name: String,
        val short: String,
        val `when`: String,
        val meta: String,
        val to: String? = null,
        val state: String,
    ) {
        val done get() = state == "done"
        val current get() = state == "current"
    }

    @Serializable
    data class Stages(val year: Int? = null, val commit: String? = null, val stages: List<Stage>) {
        val current: Stage? get() = stages.firstOrNull { it.current }
    }

    fun parseStages(text: String): Stages = lenientJson.decodeFromString(text)

    /** The site's stage list at the tip of its default branch, read by [parseStagesSource]. */
    const val STAGES_SOURCE = "https://raw.githubusercontent.com/bettergovph/ai-budget/main/src/lib/budget-stage.ts"

    private val STATES = setOf("done", "current", "future")

    /**
     * Reads `export const BUDGET_<year>_STAGES = [ { name: '…', … }, … ]`
     * from the site's TypeScript source. Null unless every entry has the
     * fields the tracker needs, so a reshaped file falls back to the bundled
     * copy instead of drawing a wrong tracker.
     */
    fun parseStagesSource(source: String): Stages? {
        val head = Regex("BUDGET_(\\d{4})_STAGES[^=]*=\\s*\\[").find(source) ?: return null
        val end = source.indexOf("];", head.range.last)
        if (end < 0) return null
        val body = source.substring(head.range.last + 1, end)
        val field = Regex("(\\w+)\\s*:\\s*('((?:[^'\\\\]|\\\\.)*)'|\"((?:[^\"\\\\]|\\\\.)*)\")")
        val stages = Regex("\\{([^{}]*)\\}").findAll(body).toList().map { obj ->
            val f = field.findAll(obj.groupValues[1]).associate { m ->
                val raw = m.groupValues[3].ifEmpty { m.groupValues[4] }
                m.groupValues[1] to raw.replace(Regex("\\\\(.)"), "$1")
            }
            val state = f["state"]?.takeIf { it in STATES } ?: return null
            Stage(
                name = f["name"] ?: return null,
                short = f["short"] ?: f["name"]!!,
                `when` = f["when"].orEmpty(),
                meta = f["meta"].orEmpty(),
                to = f["to"],
                state = state,
            )
        }
        if (stages.size < 3) return null
        return Stages(year = head.groupValues[1].toInt(), stages = stages)
    }

    fun loadStages(context: Context): Stages =
        context.assets.open("budget/stages.json").bufferedReader().use { parseStages(it.readText()) }

    // --- "We are not ignorant": every inserted and adjusted project in the FY2027 House bill ---
    // (src/lib/hgab-changes-list.ts: data/hgab/2027/changes-list.json on the data host)

    const val CHANGES_PAGE = "$SITE/hgab/2027/we-are-not-ignorant"
    const val CHANGES_JSON = "$ASSETS/hgab/2027/changes-list.json"
    const val CHANGES_CSV = "$ASSETS/hgab/2027/changes-list.csv"

    @Serializable
    data class ChangeRow(
        /** Record id in the program's projects. */
        val i: String,
        /** Program: dpwh, fmr, hfep or nia. */
        val p: String,
        /** inserted, increased or decreased. */
        val k: String,
        /** 1 = unconfirmed match, counted with the insertions. */
        val u: Int? = null,
        val s: String = "",
        val t: String,
        /** NEP amount in pesos; null = no NEP record. */
        val n: Long? = null,
        /** House bill amount in pesos; null = no House record. */
        val h: Long? = null,
        /** House minus NEP, adjusted rows only. */
        val d: Long? = null,
        /** Lines the House bill lists for this row, when more than one. */
        val m: Int? = null,
        val r: String? = null,
        val pv: String? = null,
        val pa: String? = null,
        val o: String? = null,
        val w: String? = null,
        val tr: String? = null,
        val ds: String? = null,
        val rp: List<String>? = null,
        /** Record page path on budget.bettergov.ph. */
        val x: String = "",
    ) {
        val inserted get() = k == KIND_INSERTED
        val unconfirmed get() = u == 1
    }

    @Serializable
    data class KindTotals(
        val rows: Int = 0,
        val records: Int = 0,
        @SerialName("nep_php") val nep: Long = 0,
        @SerialName("house_php") val house: Long = 0,
        @SerialName("delta_php") val delta: Long = 0,
    )

    @Serializable
    data class ChangeProgram(val key: String, val label: String, val kinds: Map<String, KindTotals> = emptyMap())

    @Serializable
    data class ChangeTotals(
        val rows: Int = 0,
        val records: Int = 0,
        @SerialName("inserted_records") val insertedRecords: Int = 0,
        @SerialName("adjusted_rows") val adjustedRows: Int = 0,
    )

    @Serializable
    data class ChangesList(
        @SerialName("fiscal_year") val fiscalYear: Int = 2027,
        @SerialName("built_at") val builtAt: String? = null,
        @SerialName("source_commit") val sourceCommit: String? = null,
        val programs: List<ChangeProgram> = emptyList(),
        val totals: ChangeTotals = ChangeTotals(),
        val rows: List<ChangeRow>,
    )

    fun parseChanges(text: String): ChangesList = lenientJson.decodeFromString(text)

    const val KIND_INSERTED = "inserted"
    const val KIND_INCREASED = "increased"
    const val KIND_DECREASED = "decreased"
    val KINDS = listOf(KIND_INSERTED, KIND_INCREASED, KIND_DECREASED)

    /** Program names as the site's tabs show them. */
    val PROGRAM_LABELS = linkedMapOf(
        "dpwh" to "DPWH",
        "fmr" to "Farm-to-Market Roads",
        "hfep" to "Health Facilities",
        "nia" to "Irrigation",
    )

    /** What a DPWH line with no district says instead. */
    val NO_DISTRICT_TEXT = mapOf(
        "central" to "No district (Central Office)",
        "regional" to "No district (regional office)",
        "office_change" to "No district (office changed from the NEP)",
        "no_office" to "No district (grouped lines name no office)",
    )

    const val DEO_MEANING = "DEO: district engineering office, the DPWH unit that carries out projects in its area. " +
        "Its number is its own and need not match the legislative district it serves."

    private val REGION_SHORT = mapOf(
        "NCR" to "NCR", "CAR" to "CAR", "I" to "Region I", "II" to "Region II", "III" to "Region III",
        "IV-A" to "Region IV-A", "MIMAROPA" to "MIMAROPA", "V" to "Region V", "VI" to "Region VI", "NIR" to "NIR",
        "VII" to "Region VII", "VIII" to "Region VIII", "IX" to "Region IX", "X" to "Region X", "XI" to "Region XI",
        "XII" to "Region XII", "XIII" to "Region XIII", "BARMM" to "BARMM",
    )

    /** One key for every way the documents print a region; null when unrecognised (regionKeyOf). */
    fun regionKey(label: String?): String? {
        if (label.isNullOrBlank()) return null
        val s = label.uppercase(Locale.ROOT).replace(Regex("[‐-―]"), "-")
        return when {
            Regex("\\bNCR\\b|NATIONAL CAPITAL|METRO MANILA").containsMatchIn(s) -> "NCR"
            Regex("\\bCAR\\b|CORDILLERA").containsMatchIn(s) -> "CAR"
            Regex("\\bBARMM\\b|BANGSAMORO|\\bARMM\\b").containsMatchIn(s) -> "BARMM"
            Regex("\\bNIR\\b|NEGROS ISLAND").containsMatchIn(s) -> "NIR"
            Regex("MIMAROPA|\\bIV-?B\\b").containsMatchIn(s) -> "MIMAROPA"
            Regex("CALABARZON|\\bIV-?A\\b").containsMatchIn(s) -> "IV-A"
            s.contains("CARAGA") -> "XIII"
            else -> Regex("\\bREGION\\s+([IVX]+)\\b").find(s)?.groupValues?.get(1)?.takeIf { it in REGION_SHORT }
        }
    }

    /** "Region V" for "REGION V - BICOL"; the label as published when unrecognised. */
    fun regionShort(label: String?): String? {
        if (label.isNullOrBlank()) return null
        return regionKey(label)?.let(REGION_SHORT::get) ?: label
    }

    /** "Batangas 2nd District Engineering Office" → "Batangas 2nd DEO". */
    fun shortOffice(label: String): String = label
        .replace(Regex("\\bSub[\\s-]*District Engineering Office\\b", RegexOption.IGNORE_CASE), "Sub-DEO")
        .replace(Regex("\\bDistrict Engineering Office\\b", RegexOption.IGNORE_CASE), "DEO")

    /** The office beside the district it serves: "1st DEO" when it shares the district's province, else the full name. */
    fun deoBadge(office: String, jurisdiction: String?): String {
        val name = office.replace(Regex("\\bDistrict Engineering Office\\b", RegexOption.IGNORE_CASE), "DEO").trim()
        val j = jurisdiction?.trim().orEmpty()
        if (j.isNotEmpty() && name.lowercase().startsWith(j.lowercase() + " ")) {
            val rest = name.substring(j.length + 1)
            if (Regex("^\\d+(st|nd|rd|th)\\b", RegexOption.IGNORE_CASE).containsMatchIn(rest) ||
                Regex("^sub-deo$", RegexOption.IGNORE_CASE).matches(rest)
            ) {
                return rest
            }
        }
        return name
    }

    /** "Rep. JB Bernos" / "Reps. A · B". */
    fun seatHolders(names: List<String>?): String? {
        if (names.isNullOrEmpty()) return null
        return (if (names.size > 1) "Reps. " else "Rep. ") + names.joinToString(" · ")
    }

    /** The muted line under a title: [lead], then a DEO [badge] when the office serves one district, then [reps]. */
    data class Meta(val lead: String, val badge: String?, val reps: String?)

    fun meta(r: ChangeRow): Meta {
        val parts = mutableListOf(PROGRAM_LABELS[r.p] ?: r.p)
        r.pa?.let(parts::add)
        regionShort(r.r)?.let(parts::add)
        r.pv?.let(parts::add)
        var badge: String? = null
        if (r.w == "office" && r.ds != null && r.o != null) {
            val office = shortOffice(r.o)
            val n = r.rp?.size ?: 1
            if (r.tr == "B") {
                parts += listOf("DPWH $office", "shared by $n districts, not split", "serves ${r.ds}")
            } else {
                val jurisdiction = r.ds.replace(Regex("\\s+(\\d+(st|nd|rd|th)|\\(lone\\))$", RegexOption.IGNORE_CASE), "")
                parts += r.ds
                badge = deoBadge(office, jurisdiction)
            }
        } else {
            if (r.o != null && r.w != "central") parts += "DPWH ${shortOffice(r.o)}"
            if (r.w != null && r.w != "office") NO_DISTRICT_TEXT[r.w]?.let(parts::add)
        }
        val reps = if (r.w == "office") seatHolders(r.rp) else null
        return Meta(parts.joinToString(" · "), badge, reps)
    }

    /**
     * Rows whose kind and program match and whose [texts] (from [searchText],
     * same order) contain every word of [query], with their place in the list.
     */
    fun filter(
        rows: List<ChangeRow>,
        texts: List<String>,
        kind: String?,
        program: String?,
        query: String,
    ): List<IndexedValue<ChangeRow>> {
        val words = query.trim().lowercase().split(Regex("\\s+")).filter { it.isNotEmpty() }
        return rows.withIndex().filter { (i, r) ->
            (kind == null || r.k == kind) &&
                (program == null || r.p == program) &&
                (words.isEmpty() || words.all(texts[i]::contains))
        }
    }

    /** What the list's search looks in: title, office, districts, region, program and representatives. */
    fun searchText(r: ChangeRow): String = listOfNotNull(
        r.t, r.o, r.ds, r.r, regionShort(r.r), r.pv, r.pa, PROGRAM_LABELS[r.p], r.rp?.joinToString(" "),
    ).joinToString(" ").lowercase()

    /** The campaign page's footnote, as published. */
    const val CHANGES_FOOTNOTE = "Amounts are as published in the NEP and House Bill 10858 (third reading). " +
        "Projects are listed by the DPWH office that carries them out; the documents do not say who asked for any project. " +
        "Matches are candidates, not findings."

    // --- Enacted budgets (GAA) 2020–2026: /api/v1/gaa (src/worker/public-api.ts) ---

    val GAA_YEARS = (2020..2026).toList()

    /** Every API response: metadata, the data, and a cursor on paged lists. */
    @Serializable
    data class Envelope<T>(
        val meta: kotlinx.serialization.json.JsonObject? = null,
        val data: T,
        @SerialName("next_cursor") val nextCursor: String? = null,
        /** House bill responses carry these; they must be shown with the data. */
        val disclaimers: List<Disclaimer> = emptyList(),
    )

    @Serializable
    data class Disclaimer(val id: String? = null, val title: String = "", val body: String = "", val url: String? = null)

    @Serializable
    data class YearFig(val count: Long = 0, val amount: Long = 0)

    /** A department or agency with figures for every year, keyed "2020"…"2026". */
    @Serializable
    data class GaaEntity(
        val id: String,
        val slug: String? = null,
        val description: String = "",
        val years: Map<String, YearFig> = emptyMap(),
    ) {
        fun amount(year: Int): Long = years[year.toString()]?.amount ?: 0
    }

    /** One node's figures for one year. */
    @Serializable
    data class GaaYearEntity(
        val id: String? = null,
        val description: String? = null,
        val year: Int,
        @SerialName("line_items") val lineItems: Long = 0,
        val amount: Long = 0,
        val share: Double? = null,
    )

    @Serializable
    data class GaaYearSnapshot(val total: GaaYearEntity, val departments: List<GaaYearEntity> = emptyList())

    @Serializable
    data class GaaYearTotal(val year: Int, @SerialName("line_items") val lineItems: Long = 0, val amount: Long = 0)

    @Serializable
    data class GaaExpenseClass(
        @SerialName("expense_code") val code: kotlinx.serialization.json.JsonPrimitive? = null,
        val label: String? = null,
        val years: Map<String, YearFig> = emptyMap(),
    ) {
        fun amount(year: Int): Long = years[year.toString()]?.amount ?: 0

        /** The site's label, else the UACS class name for the code. */
        val name: String get() = label ?: EXPENSE_CLASSES[code?.content] ?: (code?.content ?: "")
    }

    @Serializable
    data class GaaDepartment(
        val department: GaaEntity,
        @SerialName("yearly_totals") val yearlyTotals: List<GaaYearTotal> = emptyList(),
        val agencies: List<GaaEntity> = emptyList(),
        @SerialName("expense_classes") val expenseClasses: List<GaaExpenseClass> = emptyList(),
    )

    /** A program/activity/project family. */
    @Serializable
    data class GaaProgram(
        @SerialName("department_id") val departmentId: String? = null,
        @SerialName("agency_id") val agencyId: String? = null,
        @SerialName("fam_key") val key: String? = null,
        val name: String = "",
        val department: String? = null,
        val years: Map<String, YearFig> = emptyMap(),
    ) {
        fun amount(year: Int): Long = years[year.toString()]?.amount ?: 0
    }

    /** A page of programs, with how many match in all and their total. */
    data class ProgramPage(val items: List<GaaProgram>, val matched: Long?, val matchedAmount: Long?, val next: String?)

    /** UACS expense classes (GAA_META's codes: 1=PS, 2=MOOE, 3=FinEx, 6=CO). */
    val EXPENSE_CLASSES = mapOf(
        "1" to "Personnel Services",
        "2" to "Maintenance and Other Operating Expenses",
        "3" to "Financial Expenses",
        "6" to "Capital Outlays",
    )

    fun parseGaaNational(text: String): List<GaaYearTotal> = lenientJson.decodeFromString<Envelope<List<GaaYearTotal>>>(text).data

    fun parseGaaYear(text: String): GaaYearSnapshot = lenientJson.decodeFromString<Envelope<GaaYearSnapshot>>(text).data

    fun parseGaaDepartment(text: String): GaaDepartment = lenientJson.decodeFromString<Envelope<GaaDepartment>>(text).data

    fun parseGaaPrograms(text: String): ProgramPage {
        val e = lenientJson.decodeFromString<Envelope<List<GaaProgram>>>(text)
        val meta = e.meta
        return ProgramPage(
            e.data,
            meta?.scalar("matched")?.toDoubleOrNull()?.toLong(),
            meta?.scalar("matched_amount")?.toDoubleOrNull()?.toLong(),
            e.nextCursor,
        )
    }

    fun parseGaaSearch(text: String): List<GaaProgram> = lenientJson.decodeFromString<Envelope<List<GaaProgram>>>(text).data

    // --- National Expenditure Program 2027: /api/v1/nep/2027 ---

    /** An FY2027 NEP figure with its FY2026 GAA baseline: departments carry id/line_items, rollup rows code/count. */
    @Serializable
    data class NepRow(
        val id: String? = null,
        val code: String? = null,
        val description: String? = null,
        @SerialName("department_id") val departmentId: String? = null,
        @SerialName("line_items") val lineItems: Long? = null,
        val count: Long? = null,
        val amount: Long = 0,
        @SerialName("base_amount") val baseAmount: Long = 0,
        val delta: Long = 0,
        val pct: Double? = null,
    ) {
        val label: String get() = description?.takeIf { it.isNotBlank() } ?: code ?: id ?: ""

        /** `__other__` is a remainder row, `__unassigned__` untagged rows. */
        val isRemainder: Boolean get() = code == "__other__" || code == "__unassigned__"
    }

    @Serializable
    data class NepOverview(
        val national: NepRow,
        val departments: List<NepRow> = emptyList(),
        @SerialName("expense_classes") val expenseClasses: List<NepRow> = emptyList(),
        val regions: List<NepRow> = emptyList(),
        @SerialName("top_funds") val topFunds: List<NepRow> = emptyList(),
        @SerialName("top_programs") val topPrograms: List<NepRow> = emptyList(),
        @SerialName("top_movers_up") val moversUp: List<NepRow> = emptyList(),
        @SerialName("top_movers_down") val moversDown: List<NepRow> = emptyList(),
    )

    @Serializable
    data class NepDepartment(
        val department: NepRow,
        val agencies: List<NepRow> = emptyList(),
        val programs: List<NepRow> = emptyList(),
        @SerialName("expense_classes") val expenseClasses: List<NepRow> = emptyList(),
        val funds: List<NepRow> = emptyList(),
        val regions: List<NepRow> = emptyList(),
        @SerialName("top_objects") val topObjects: List<NepRow> = emptyList(),
        @SerialName("top_movers_up") val moversUp: List<NepRow> = emptyList(),
        @SerialName("top_movers_down") val moversDown: List<NepRow> = emptyList(),
    )

    fun parseNepOverview(text: String): NepOverview = lenientJson.decodeFromString<Envelope<NepOverview>>(text).data

    fun parseNepDepartment(text: String): NepDepartment = lenientJson.decodeFromString<Envelope<NepDepartment>>(text).data

    /** "+12.3%", "−4.0%", or "new" when there was no FY2026 baseline. */
    fun pctText(pct: Double?): String = when {
        pct == null -> "new"
        else -> (if (pct < 0) "−" else "+") + String.format(Locale.US, if (kotlin.math.abs(pct) >= 10) "%.0f%%" else "%.1f%%", kotlin.math.abs(pct))
    }

    // --- House bill 2027 (HB 10858) against the NEP: /api/v1/hgab/2027 (src/worker/hgab-api.ts) ---

    /** The six comparison groups, in the site's order (src/lib/hgab.ts BRIDGE_ORDER). */
    val HGAB_GROUPS = listOf("house_only", "nep_only", "unchanged", "increased", "decreased", "scope_review")

    @Serializable
    data class HgabGroup(
        val group: String = "",
        val label: String = "",
        val sub: String? = null,
        val rows: Long = 0,
        val php: Double? = null,
        @SerialName("unconfirmed_rows") val unconfirmedRows: Long = 0,
    )

    @Serializable
    data class HgabBridge(
        @SerialName("house_stage_label") val houseStageLabel: String? = null,
        @SerialName("net_php") val netPhp: Double? = null,
        val groups: Map<String, HgabGroup> = emptyMap(),
    ) {
        val ordered: List<HgabGroup> get() = HGAB_GROUPS.mapNotNull { groups[it] }
    }

    @Serializable
    data class HgabTotals(
        @SerialName("nep_php") val nep: Double? = null,
        @SerialName("hgab2_php") val hgab2: Double? = null,
        @SerialName("hgab3_php") val hgab3: Double? = null,
    )

    @Serializable
    data class HgabDataset(
        val key: String,
        val label: String = "",
        val short: String? = null,
        val agency: String? = null,
        val summary: String? = null,
        @SerialName("house_stage") val houseStage: String? = null,
        @SerialName("house_stage_label") val houseStageLabel: String? = null,
        val totals: HgabTotals = HgabTotals(),
        @SerialName("unconfirmed_rows") val unconfirmedRows: Long = 0,
        val bridge: HgabBridge? = null,
    ) {
        /** The House amount the dataset is compared at (DPWH: third reading). */
        val house: Double? get() = if (houseStage == "hgab2") totals.hgab2 else totals.hgab3 ?: totals.hgab2
    }

    @Serializable
    data class HgabOverview(val title: String = "", val summary: String = "", val datasets: List<HgabDataset> = emptyList())

    @Serializable
    data class HgabPdfUrls(val nep: String? = null, val hgab2: String? = null, val hgab3: String? = null)

    @Serializable
    data class HgabProject(
        val id: String,
        val dataset: String = "",
        val title: String? = null,
        val program: String? = null,
        val pap: String? = null,
        val region: String? = null,
        val office: String? = null,
        @SerialName("status_label") val statusLabel: String? = null,
        @SerialName("bridge_group") val group: String? = null,
        @SerialName("group_label") val groupLabel: String? = null,
        val held: Boolean = false,
        @SerialName("nep_php") val nep: Double? = null,
        @SerialName("house_php") val house: Double? = null,
        @SerialName("delta_php") val delta: Double? = null,
        @SerialName("pdf_url") val pdf: HgabPdfUrls? = null,
    ) {
        /** The record's page on the site. */
        val url: String get() = "$SITE/hgab/2027/$dataset/p/" + java.net.URLEncoder.encode(id, "UTF-8").replace("+", "%20")
    }

    @Serializable
    data class HgabSums(
        @SerialName("nep_php") val nep: Double? = null,
        @SerialName("hgab3_php") val hgab3: Double? = null,
        @SerialName("hgab2_php") val hgab2: Double? = null,
        @SerialName("unconfirmed_rows") val unconfirmedRows: Long = 0,
    )

    @Serializable
    data class HgabProjects(
        val total: Long = 0,
        val sums: HgabSums? = null,
        val rows: List<HgabProject> = emptyList(),
        @SerialName("next_offset") val nextOffset: Int? = null,
    )

    @Serializable
    data class HgabAttribution(val code: String? = null, val label: String? = null, val meaning: String? = null)

    @Serializable
    data class HgabRep(val name: String? = null, val seat: String? = null, @SerialName("profile_url") val profileUrl: String? = null)

    @Serializable
    data class HgabOffice(val id: String? = null, val name: String = "", @SerialName("tier_text") val tierText: String? = null)

    @Serializable
    data class HgabHeadline(
        @SerialName("fy2026_gaa_php") val gaa2026: Double? = null,
        @SerialName("fy2027_nep_php") val nep2027: Double? = null,
        @SerialName("fy2027_hgab3_php") val house2027: Double? = null,
        @SerialName("shared_office_total") val shared: Boolean = false,
        val note: String? = null,
    )

    @Serializable
    data class HgabVsProposal(
        @SerialName("nep_php") val nep: Double? = null,
        @SerialName("hgab3_php") val house: Double? = null,
        @SerialName("delta_php") val delta: Double? = null,
        @SerialName("unconfirmed_rows") val unconfirmedRows: Long = 0,
    )

    @Serializable
    data class HgabDistrict(
        val id: String,
        val label: String = "",
        val jurisdiction: String? = null,
        val region: String? = null,
        val attribution: HgabAttribution? = null,
        val representative: HgabRep? = null,
        val offices: List<HgabOffice> = emptyList(),
        val headline: HgabHeadline = HgabHeadline(),
        @SerialName("fy2027_vs_proposal") val vsProposal: HgabVsProposal = HgabVsProposal(),
        val url: String? = null,
    )

    @Serializable
    data class HgabDistricts(
        val total: Long = 0,
        val districts: List<HgabDistrict> = emptyList(),
        @SerialName("next_offset") val nextOffset: Int? = null,
    )

    /** A House bill response's data with the disclaimers that came with it. */
    data class WithDisclaimers<T>(val data: T, val disclaimers: List<Disclaimer>)

    fun parseHgabOverview(text: String): WithDisclaimers<HgabOverview> =
        lenientJson.decodeFromString<Envelope<HgabOverview>>(text).let { WithDisclaimers(it.data, it.disclaimers) }

    fun parseHgabProjects(text: String): WithDisclaimers<HgabProjects> =
        lenientJson.decodeFromString<Envelope<HgabProjects>>(text).let { WithDisclaimers(it.data, it.disclaimers) }

    fun parseHgabDistricts(text: String): WithDisclaimers<HgabDistricts> =
        lenientJson.decodeFromString<Envelope<HgabDistricts>>(text).let { WithDisclaimers(it.data, it.disclaimers) }

    fun pesoShort(v: Double?): String = if (v == null) "—" else shortPeso(kotlin.math.round(v).toLong())

    // --- Budget hearings: /api/v1/hearings (src/worker/hearings-api.ts) ---

    @Serializable
    data class Hearing(
        @SerialName("video_id") val videoId: String,
        val title: String = "",
        val agency: String? = null,
        @SerialName("hearing_date") val date: String? = null,
        @SerialName("length_text") val length: String? = null,
        @SerialName("youtube_url") val youtubeUrl: String? = null,
        @SerialName("page_url") val pageUrl: String? = null,
        @SerialName("has_record") val hasRecord: Boolean = false,
        @SerialName("topic_count") val topicCount: Int? = null,
    )

    @Serializable
    data class Position(val who: String = "", val position: String = "")

    @Serializable
    data class Moment(
        val seconds: Double? = null,
        val timestamp: String? = null,
        val speaker: String? = null,
        val side: String? = null,
        val said: String = "",
        val url: String? = null,
    )

    @Serializable
    data class Topic(
        val index: Int = 0,
        val topic: String = "",
        val status: String? = null,
        val summary: String? = null,
        val question: String? = null,
        @SerialName("agency_position") val agencyPosition: String? = null,
        val outcome: String? = null,
        val timestamp: String? = null,
        val url: String? = null,
        val positions: List<Position> = emptyList(),
        val thread: List<Moment> = emptyList(),
    )

    /** A hearing's topics, with the hearing's title, agency and date from the response's meta. */
    data class HearingRecord(val title: String?, val agency: String?, val date: String?, val topics: List<Topic>)

    fun parseHearings(text: String): List<Hearing> = lenientJson.decodeFromString<Envelope<List<Hearing>>>(text).data

    fun parseHearingTopics(text: String): HearingRecord {
        val e = lenientJson.decodeFromString<Envelope<List<Topic>>>(text)
        return HearingRecord(e.meta?.string("title"), e.meta?.string("agency"), e.meta?.string("hearing_date"), e.data)
    }

    /** "2026-08-12T…" → "Aug 12, 2026"; the text as given when it isn't a date. */
    fun shortDate(iso: String?): String? = iso?.let {
        runCatching {
            java.time.LocalDate.parse(it.take(10)).format(java.time.format.DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.US))
        }.getOrDefault(it)
    }

    private val pesoFormat = NumberFormat.getIntegerInstance(Locale.US)

    fun peso(n: Long): String = "₱" + pesoFormat.format(n)

    fun signedPeso(n: Long): String = (if (n < 0) "−" else "+") + peso(kotlin.math.abs(n))

    /** "₱1.85B", "₱302.1M": short amounts for totals. */
    fun shortPeso(n: Long): String {
        val a = kotlin.math.abs(n).toDouble()
        val sign = if (n < 0) "−" else ""
        return when {
            a >= 1e12 -> sign + "₱" + trim(a / 1e12) + "T"
            a >= 1e9 -> sign + "₱" + trim(a / 1e9) + "B"
            a >= 1e6 -> sign + "₱" + trim(a / 1e6) + "M"
            else -> sign + peso(kotlin.math.abs(n))
        }
    }

    private fun trim(v: Double): String = String.format(Locale.US, if (v >= 100) "%.0f" else if (v >= 10) "%.1f" else "%.2f", v)
}
