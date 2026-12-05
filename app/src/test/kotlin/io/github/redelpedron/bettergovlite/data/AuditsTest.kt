package io.github.redelpedron.bettergovlite.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Shapes follow bettergovph/audits web/worker/api.ts (getOverview, searchLgus,
 * getLgu) and the files under web/public/data/nga at commit 160f7df; figures are Makati's
 * and DPWH's CY 2025 rows from that commit's data.
 */
class AuditsTest {

    private val overview = """
        {"meta":{"years":[2002,2025],"latest_year":2025,"entity_count":1934},
         "data":{"years":[2024,2025],"latestYear":2025,"entityCount":1934,
          "nationalByYear":[{"year":2024,"std":"IPSAS","all":{"assets":1.0}},
                            {"year":2025,"std":"IPSAS","all":{"lguCount":1723,"assets":4891961468000.0,"revenue":1241918283000.0}}],
          "opinionsByYear":[{"year":2024,"total":1700,"Unmodified":200},
                            {"year":2025,"total":1707,"Unmodified":273,"Qualified":1399,"Adverse":4,"Disclaimer":5,"Not Audited":26}],
          "findingsSummary":{"totalFindings":40487,"byCategory":[{"category":"PPE & Land","count":14411}]},
          "peerBenchmarks":{},"highlights":{}}}
    """.trimIndent()

    @Test
    fun `overview reads the latest year's opinions and totals`() {
        val o = Audits.parseOverview(overview)
        assertEquals(2025, o.latestYear)
        assertEquals(1934, o.entityCount)
        val ops = o.opinions!!
        assertEquals(273, ops.byOpinion["Unmodified"])
        assertEquals(26, ops.byOpinion["Not Audited"])
        assertEquals(1707, ops.total)
        assertEquals(4891961468000.0, o.assets!!, 0.0)
        assertEquals(40487, o.totalFindings)
    }

    @Test(expected = ApiException::class)
    fun `an overview without data is a parse error`() {
        Audits.parseOverview("""{"error":"not_found","message":"x"}""")
    }

    @Test
    fun `search results keep the total and nullable fields`() {
        val page = Audits.parseLgus(
            """
            {"meta":{"total":2,"limit":30,"offset":0,"sort":"assets","order":"desc","filters":{"q":"makati"}},
             "data":[{"slug":"city-makati","type":"city","name":"Makati","province":null,"region":"NCR","psgc_code":"1380300000",
                      "income_class":"1st","population_ref":309770,"latest_year":2025,"latest_assets_php":249220765000.0,
                      "latest_revenue_php":23787436000.0,"latest_opinion":"Unmodified","latest_findings_count":0,"years_reported":24,
                      "url":"https://audits.bettergov.ph/lgu/city-makati"},
                     {"slug":"mun-x","type":"municipality","name":"X","region":"R07","latest_opinion":null}]}
            """.trimIndent(),
        )
        assertEquals(2, page.total)
        assertEquals("Makati", page.items[0].name)
        assertEquals("Unmodified", page.items[0].latestOpinion)
        assertNull(page.items[1].latestAssets)
        assertEquals("NCR", Audits.place(page.items[0].province, page.items[0].region))
        assertEquals("Cebu · R07", Audits.place("Cebu", "R07"))
    }

    @Test
    fun `an LGU file reads the year's statement, opinions and findings`() {
        val f = Audits.parseLgu(
            """
            {"meta":{"slug":"city-makati","inspected_year":2025,"years_available":[2024,2025],
                     "source_file":"2025_Volume_I.pdf","source_page":207},
             "data":{"profile":{"lguId":1622,"slug":"city-makati","type":"city","name":"Makati","province":"","region":"NCR",
                                "psgc":"1380300000","incomeClass":"1st","cityClass":"HUC","pop2024":309770,"assets_cagr_pct":5.1},
              "reconstructed_statement":{"fiscal_year":2025,"accounting_standard":"IPSAS","has_submitted_fs":true,
                "statement_of_financial_position":{"assets_php":249220765000.0,"liabilities_php":21971358000.0,"equity_php":227249406000.0,"assets_yoy_pct":3.2},
                "statement_of_financial_performance":{"revenue_php":23787436000.0,"expenses_php":23954715000.0,"surplus_deficit_php":-643219000.0,"revenue_yoy_pct":null},
                "statement_of_cash_flows":{"cash_ending_php":28486620000.0},
                "audit_opinion":{"fy":2025,"opinion":"Unmodified"}},
              "per_capita_metrics":{"reference_population":309770,"revenue_per_capita_php":76791.4,"debt_to_assets_pct":8.82},
              "timeline_financials":[{"fy":2024,"submitted":1,"assets":241000000000.0},{"fy":2025,"submitted":1,"assets":249220765000.0,"sourceFile":"2025_Volume_I.pdf"}],
              "audit_opinions":[{"fy":2024,"opinion":"Qualified","rawOpinion":"Qualified","sourceFile":"2024_Volume_II.pdf","sourcePage":9,
                                 "findings":[{"cat":"PPE & Land","text":"Unreconciled PPE.","amt":278181211.84,"pg":274}]},
                                {"fy":2025,"opinion":"Unmodified","rawOpinion":"Unmodified","sourceFile":"2025_Volume_II.pdf","sourcePage":5,"findings":[]}],
              "barangay_aggregates":[]}}
            """.trimIndent(),
        )
        assertEquals("Makati", f.profile.name)
        assertEquals(2025, f.year)
        assertEquals(listOf(2024, 2025), f.years)
        assertTrue(f.submitted)
        assertEquals(-643219000.0, f.surplus!!, 0.0)
        assertNull(f.revenueChange)
        assertEquals(309770L, f.population)
        assertEquals("Unmodified", f.opinion!!.opinion)
        assertEquals(1, f.opinions.first { it.fy == 2024 }.findings.size)
        assertEquals(274, f.opinions.first { it.fy == 2024 }.findings[0].page)
        assertEquals("2025_Volume_I.pdf", f.sourceFile)
        assertEquals(2, f.timeline.size)
    }

    @Test
    fun `departments and a department file read the site's JSON`() {
        val list = Audits.parseDepartments(
            """
            {"generatedAt":"2026","count":2,"activeCount":1,"departments":[
              {"id":21,"slug":"dpwh","code":"DPWH","name":"Department of Public Works and Highways","category":"executive","isActive":true,
               "latestYear":2025,"agencyCount":1,"latestAssets":4597319664000.0,"latestOpinions":{"Unmodified":0,"Qualified":1,"Adverse":0,"Disclaimer":0},
               "latestFindingsCount":5},
              {"id":283,"slug":"armm","name":"Autonomous Region in Muslim Mindanao","isActive":false,"latestYear":2019}]}
            """.trimIndent(),
        )
        assertEquals(2, list.size)
        assertFalse(list[1].isActive)
        assertEquals(1, list[0].latestOpinions["Qualified"])

        val d = Audits.parseDepartment(
            """
            {"meta":{"id":21,"slug":"dpwh","code":"DPWH","name":"Department of Public Works and Highways","availableYears":[2024,2025]},
             "history":[{"year":2025,"agencyCount":1,"assets":4597319664000.0,"obligationRatePct":79.4,"opinions":{"Qualified":1},"findingsCount":5}],
             "statementsByYear":{"2025":{"sfp":[]}},
             "agenciesByYear":{},
             "opinionsByYear":{"2025":[{"id":168,"agencyName":"Department of Public Works and Highways (DPWH)","acronym":"DPWH","opinion":"Qualified",
                                        "reasonsText":"- Due to accounting errors","sourcePage":275}]},
             "findingsByYear":{"2025":[{"id":155,"categoryTitle":"Infrastructure projects","agencyName":"DPWH","projectOrFund":"Various projects",
                                        "observation":"Deficiencies in project planning","recommendation":null,"amount":531280750000.0,"sourcePage":384}]},
             "priorRecsByYear":{},"complianceByYear":{}}
            """.trimIndent(),
        )
        assertEquals(listOf(2025, 2024), d.years)
        assertEquals(79.4, d.year(2025)!!.obligationRatePct!!, 0.0)
        assertEquals("Qualified", d.opinions(2025).single().opinion)
        assertEquals(384, d.findings(2025).single().sourcePage)
        assertTrue(d.findings(2024).isEmpty())
    }

    @Test(expected = ApiException::class)
    fun `an empty department list is refused, so a kept copy is used instead`() {
        Audits.parseDepartments("""{"departments":[]}""")
    }

    @Test
    fun `opinions get tones and links point at the site and its PDFs`() {
        assertEquals(Audits.Tone.Clean, Audits.tone("Unmodified"))
        assertEquals(Audits.Tone.Caution, Audits.tone("Qualified"))
        assertEquals(Audits.Tone.Bad, Audits.tone("Disclaimer"))
        assertEquals(Audits.Tone.None, Audits.tone("Not Audited"))
        assertEquals("https://audits.bettergov.ph/lgu/city-makati?fy=2024", Audits.lguPage("city-makati", 2024))
        assertEquals("https://audits.bettergov.ph/nga/departments/dpwh", Audits.ngaPage("dpwh"))
        assertEquals("https://audits-assets.bettergov.ph/pdfs/lgu/2025_Volume_II.pdf#page=5", Audits.lguPdf("2025_Volume_II.pdf", 5))
        assertEquals("+3.2%", Audits.change(3.2))
        assertEquals("−4.0%", Audits.change(-4.0))
    }

    @Test
    fun `an HTML page shell is not read as data`() {
        val html = "<!doctype html><html><body><div id=root></div></body></html>"
        assertTrue(runCatching { Audits.parseDepartment(html) }.isFailure)
        assertTrue(runCatching { Audits.parseDepartments(html) }.isFailure)
    }

    @Test
    fun `lettered parts become a list, with peso signs and no list tail`() {
        val f = Audits.formatFinding(
            "Cash-in-Bank balances of P3.538 billion as of December 31, 2018 was doubtful due to (a) reconciling items " +
                "totalling P10.164 million; (b) closed bank accounts totalling P14.486 million were still carried in the books; " +
                "and (c) discrepancies accumulated to P26.377 million; and,",
        )
        assertEquals("Cash-in-Bank balances of ₱3.538 billion as of December 31, 2018 was doubtful due to", f.lead)
        assertEquals(listOf("(a)", "(b)", "(c)"), f.items.map { it.marker })
        assertEquals("Reconciling items totalling ₱10.164 million", f.items[0].text)
        assertEquals("Discrepancies accumulated to ₱26.377 million.", f.items[2].text)
        assertFalse(f.damaged)
    }

    @Test
    fun `a repeated marker is dropped and bare markers and roman parts are read`() {
        val f = Audits.formatFinding("PPE was not validated, including: (a) (a) 925 items below threshold; (b) unidentified accounts; (c) a discrepancy.")
        assertEquals(listOf("(a)", "(b)", "(c)"), f.items.map { it.marker })
        assertEquals("925 items below threshold", f.items[0].text)

        val bare = Audits.formatFinding("PPE is doubtful due to: a) Misclassification of accounts. b) Items below the threshold. c) Incomplete cleansing.")
        assertEquals(3, bare.items.size)
        assertFalse(bare.damaged)

        val roman = Audits.formatFinding("Costs were not accounted for, including (i) materials not recorded and (ii) labor costs excluded from CIP.")
        assertEquals(listOf("(i)", "(ii)"), roman.items.map { it.marker })
    }

    @Test
    fun `references like Section 6(a) and single parts stay as text`() {
        val f = Audits.formatFinding("Records were not kept, contrary to Section 6(a) of COA Circular 2020-006.")
        assertTrue(f.items.isEmpty())
        assertEquals("Records were not kept, contrary to Section 6(a) of COA Circular 2020-006.", f.lead)
    }

    @Test
    fun `text that lost words in extraction is flagged, abbreviations are not`() {
        assertTrue(Audits.formatFinding("PPEs with a reported year-end net book value of million; and PEs recorded.").damaged)
        assertTrue(Audits.formatFinding("Cashbooks were not balanced. redit memos totaling ₱28.086 million were unrecorded.").damaged)
        assertFalse(Audits.formatFinding("In violation of Section 124, MNGAS for LGU, Vol. I. thus the existence could not be ascertained.").damaged)
        assertFalse(Audits.formatFinding("The 2,610 sq. meters parcel of land and Bldgs. and Other Structures were not recorded.").damaged)
    }
}
