package io.github.redelpedron.bettergovlite.data

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BudgetTest {

    // As in bettergovph/ai-budget src/lib/budget-stage.ts at 644c360 (trimmed to the array).
    private val stageSource = """
        export const BUDGET_2027_STAGES: readonly BudgetStage[] = [
          { name: 'NEP', short: 'NEP', when: 'Aug 2026', meta: 'Submitted by the President to Congress', to: '/2027', state: 'done' },
          { name: 'House hearings', short: 'Hearings', when: 'Aug–Sep 2026', meta: 'Agencies answer questions on their budgets', to: '/hearings', state: 'done' },
          { name: 'House bill', short: 'House bill', when: 'Approved', meta: 'HB 10858, approved on 3rd reading', to: '/hgab/2027/overview', state: 'done' },
          { name: 'Senate', short: 'Senate', when: 'Now', meta: "Finance Committee's report (Nov 2026); floor vote next", to: '/senate/2027/overview', state: 'current' },
          { name: 'Bicameral', short: 'Bicameral', when: 'Then', meta: 'Both chambers settle on one text', state: 'future' },
          { name: 'Enacted budget (GAA)', short: 'GAA', when: 'Last', meta: 'Signed into law; FY2020–2026 so far', to: '/gaa', state: 'future' },
        ];
    """.trimIndent()

    @Test
    fun readsTheSitesStageSource() {
        val s = Budget.parseStagesSource(stageSource)!!
        assertEquals(2027, s.year)
        assertEquals(6, s.stages.size)
        assertEquals("Senate", s.current!!.name)
        assertEquals("Finance Committee's report (Nov 2026); floor vote next", s.current!!.meta)
        assertNull(s.stages[4].to)
    }

    @Test
    fun bundledStagesMatchTheSource() {
        val bundled = Budget.parseStages(File("src/main/assets/budget/stages.json").readText())
        assertEquals(Budget.parseStagesSource(stageSource)!!.stages, bundled.stages)
        assertEquals(2027, bundled.year)
    }

    @Test
    fun reshapedSourceFallsBack() {
        assertNull(Budget.parseStagesSource("export const STAGES = []"))
        assertNull(Budget.parseStagesSource(stageSource.replace("state: 'future'", "state: 'later'")))
    }

    @Test
    fun regionsAndOffices() {
        assertEquals("Region V", Budget.regionShort("REGION V - BICOL"))
        assertEquals("Region IV-A", Budget.regionShort("Region IVA - CALABARZON"))
        assertEquals("MIMAROPA", Budget.regionShort("REGION IVB - MIMAROPA"))
        assertEquals("NIR", Budget.regionShort("NEGROS ISLAND REGION (NIR)"))
        assertEquals("Nationwide", Budget.regionShort("Nationwide"))
        assertEquals("Batangas 2nd DEO", Budget.shortOffice("Batangas 2nd District Engineering Office"))
        assertEquals("1st DEO", Budget.deoBadge("Davao de Oro 1st District Engineering Office", "Davao de Oro"))
        assertEquals("Ifugao 1st DEO", Budget.deoBadge("Ifugao 1st District Engineering Office", "Benguet"))
        assertEquals("Reps. A · B", Budget.seatHolders(listOf("A", "B")))
    }

    private val sample = """
        {"schema":1,"fiscal_year":2027,"built_at":"2026-10-27T10:00:00.000Z","source_commit":"abc",
         "legend":{},"programs":[{"key":"dpwh","label":"DPWH","house_stage":"hgab3","kinds":{"inserted":{"rows":2,"records":2,"nep_php":0,"house_php":3418571000,"delta_php":0,"unconfirmed_rows":0,"unconfirmed_php":0}}}],
         "totals":{"rows":3,"records":3,"inserted_records":2,"adjusted_rows":1},
         "rows":[
          {"i":"a1","p":"dpwh","k":"inserted","s":"Inserted","t":"Daang Maharlika Road Development Project - Package B3-A","n":null,"h":1845741000,"d":null,"r":"REGION V - BICOL","o":"Central Office","w":"central","tr":null,"ds":null,"rp":null,"x":"/hgab/2027/dpwh/p/a1"},
          {"i":"a2","p":"dpwh","k":"inserted","u":1,"s":"Inserted","t":"Road in Davao de Oro","n":null,"h":1572830000,"d":null,"m":2,"r":"Region XI","o":"Davao de Oro 1st District Engineering Office","w":"office","tr":"A","ds":"Davao de Oro 2nd","rp":["Rep. One"],"x":"/hgab/2027/dpwh/p/a2"},
          {"i":"b1","p":"fmr","k":"increased","s":"Increased","t":"Farm road","n":1000,"h":1500,"d":500,"r":"CAR","pa":"FMR","o":null,"w":null,"tr":null,"ds":null,"rp":null,"x":"/hgab/2027/fmr/p/b1","future_field":true}
         ]}
    """.trimIndent()

    @Test
    fun parsesAndDescribesRows() {
        val list = Budget.parseChanges(sample)
        assertEquals(3, list.rows.size)
        assertEquals(3, list.totals.records)
        assertEquals(1845741000L, list.rows[0].h)
        assertTrue(list.rows[1].unconfirmed)

        assertEquals("DPWH · Region V · No district (Central Office)", Budget.meta(list.rows[0]).lead)
        val m = Budget.meta(list.rows[1])
        assertEquals("DPWH · Region XI · Davao de Oro 2nd", m.lead)
        assertEquals("1st DEO", m.badge)
        assertEquals("Rep. Rep. One", m.reps)
        assertEquals("Farm-to-Market Roads · FMR · CAR", Budget.meta(list.rows[2]).lead)
    }

    @Test
    fun filtersByKindProgramAndWords() {
        val rows = Budget.parseChanges(sample).rows
        val texts = rows.map(Budget::searchText)
        assertEquals(2, Budget.filter(rows, texts, Budget.KIND_INSERTED, null, "").size)
        assertEquals(listOf(2), Budget.filter(rows, texts, null, "fmr", "").map { it.index })
        assertEquals(listOf(1), Budget.filter(rows, texts, null, null, "davao one").map { it.index })
        assertEquals(0, Budget.filter(rows, texts, Budget.KIND_DECREASED, null, "").size)
    }

    @Test
    fun amounts() {
        assertEquals("₱1,845,741,000", Budget.peso(1845741000))
        assertEquals("−₱500", Budget.signedPeso(-500))
        assertEquals("+₱500", Budget.signedPeso(500))
    }

    @Test
    fun specialSectionsDegrade() {
        assertEquals(Special.Availability.Live, Special.availability(served = true, hasCopy = false))
        assertEquals(Special.Availability.Archived, Special.availability(served = false, hasCopy = true))
        assertEquals(Special.Availability.Hidden, Special.availability(served = false, hasCopy = false))
        assertEquals(Special.Availability.Offline, Special.availability(served = null, hasCopy = true))
        assertEquals(Special.Availability.Hidden, Special.availability(served = null, hasCopy = false))
        assertEquals(Special.Status.Archived, Special.statusAfter(ApiError.Http(410)))
        assertEquals(Special.Status.Offline, Special.statusAfter(ApiError.Http(503)))
        assertEquals(Special.Status.Offline, Special.statusAfter(ApiError.Network))
        assertNull(Special.statusAfter(ApiError.Parse))
    }

    @Test
    fun parsesGaaResponses() {
        val national = Budget.parseGaaNational(
            """{"meta":{"dataset":"gaa","years":[2020],"currency":"PHP","scale":"pesos","departments":38},"data":[{"year":2025,"line_items":10,"amount":6326300000000},{"year":2026,"line_items":12,"amount":6793000000000}]}""",
        )
        assertEquals(6793000000000L, national[1].amount)

        val year = Budget.parseGaaYear(
            """{"meta":{"dataset":"gaa","year":2026},"data":{"total":{"year":2026,"line_items":12,"amount":900},"departments":[{"id":"07","slug":"deped","description":"Department of Education","year":2026,"line_items":5,"amount":600,"share":0.666667}]}}""",
        )
        assertEquals("07", year.departments[0].id)
        assertEquals(0.666667, year.departments[0].share!!, 1e-9)

        val dept = Budget.parseGaaDepartment(
            """{"meta":{"department_id":"07"},"data":{"department":{"id":"07","slug":"deped","description":"Department of Education","amount_2026":null,"years":{"2026":{"count":5,"amount":600}}},
               "yearly_totals":[{"year":2026,"line_items":5,"amount":600}],
               "agencies":[{"id":"07001","description":"Office of the Secretary","department_id":"07","years":{"2026":{"count":5,"amount":600}}}],
               "expense_classes":[{"expense_code":1,"label":null,"years":{"2026":{"count":3,"amount":400}}},{"expense_code":"6","label":"Capital Outlays","years":{}}]}}""",
        )
        assertEquals(600L, dept.department.amount(2026))
        assertEquals(0L, dept.department.amount(2020))
        assertEquals("Personnel Services", dept.expenseClasses[0].name)
        assertEquals("Capital Outlays", dept.expenseClasses[1].name)

        val page = Budget.parseGaaPrograms(
            """{"meta":{"matched":120,"matched_amount":5000},"data":[{"department_id":"07","agency_id":"07001","fam_key":"k","name":"Basic Education","ids_count":3,"years":{"2026":{"count":1,"amount":5000}}}],"next_cursor":"abc"}""",
        )
        assertEquals(120L, page.matched)
        assertEquals("abc", page.next)
        assertEquals(5000L, page.items[0].amount(2026))
    }

    @Test
    fun parsesNepResponses() {
        val o = Budget.parseNepOverview(
            """{"meta":{"dataset":"nep"},"data":{"national":{"line_items":532313,"amount":7200000000000,"base_amount":6793000000000,"delta":407000000000,"pct":5.99},
               "departments":[{"id":"07","slug":"deped","description":"DepEd","section":"x","line_items":9,"amount":900,"base_amount":1000,"delta":-100,"pct":-10.0,"agencies":3}],
               "expense_classes":[{"code":"1","description":"Personnel Services","extra":null,"count":5,"amount":10,"base_amount":0,"delta":10,"pct":null}],
               "regions":[],"top_funds":[],"top_programs":[{"department_id":"07","code":"p1","description":"Basic Education","count":1,"amount":5,"base_amount":4,"delta":1,"pct":25}],
               "top_movers_up":[],"top_movers_down":[]}}""",
        )
        assertEquals(532313L, o.national.lineItems)
        assertEquals("DepEd", o.departments[0].label)
        assertEquals("−10%", Budget.pctText(o.departments[0].pct))
        assertEquals("new", Budget.pctText(o.expenseClasses[0].pct))
        assertEquals("+6.0%", Budget.pctText(o.national.pct))
        assertEquals("07", o.topPrograms[0].departmentId)

        val d = Budget.parseNepDepartment(
            """{"meta":{},"data":{"department":{"id":"07","description":"DepEd","line_items":9,"amount":900,"base_amount":1000,"delta":-100,"pct":-10},
               "agencies":[],"programs":[],"expense_classes":[],"funds":[],"regions":[],
               "top_objects":[{"code":"__other__","description":"Other (3 more)","extra":null,"count":3,"amount":2,"base_amount":1,"delta":1,"pct":100}],
               "top_operating_units":[],"top_divisions":[],"top_movers_up":[],"top_movers_down":[]}}""",
        )
        assertTrue(d.topObjects[0].isRemainder)
    }

    @Test
    fun parsesHouseBillResponses() {
        val o = Budget.parseHgabOverview(
            """{"meta":{},"disclaimers":[{"id":"no-allegations","title":"Not an allegation","body":"Matches are candidates.","url":"/hgab/2027/methodology#disclaimer"}],
               "data":{"title":"FY2027 House bill","summary":"For the four programs","datasets":[{"key":"dpwh","label":"DPWH infrastructure","short":"DPWH","house_stage":"hgab3","house_stage_label":"Third reading",
               "totals":{"nep_php":100.0,"hgab2_php":120,"hgab3_php":130,"api_php":null,"not_additive_across_versions":true},"unconfirmed_rows":2,
               "bridge":{"house_stage":"hgab3","net_php":30,"groups":{"nep_only":{"group":"nep_only","label":"In the NEP only","sub":"deletion candidates","rows":3,"php":-5},"house_only":{"group":"house_only","label":"In the House bill only","rows":4,"php":35}}}}]}}""",
        )
        assertEquals("Not an allegation", o.disclaimers[0].title)
        val d = o.data.datasets[0]
        assertEquals(130.0, d.house!!, 0.0)
        assertEquals(listOf("house_only", "nep_only"), d.bridge!!.ordered.map { it.group })

        val p = Budget.parseHgabProjects(
            """{"meta":{},"disclaimers":[],"data":{"total":2,"sums":{"nep_php":null,"hgab3_php":5,"unconfirmed_rows":0},
               "rows":[{"id":"dpwh:1|a","dataset":"dpwh","title":"Road","status_label":"Inserted","bridge_group":"house_only","held":false,"nep_php":null,"house_php":5,"delta_php":null,"pdf_url":{"nep":null,"hgab2":null,"hgab3":"https://x/y.pdf#page=3"}}],"next_offset":null}}""",
        )
        assertEquals("https://budget.bettergov.ph/hgab/2027/dpwh/p/dpwh%3A1%7Ca", p.data.rows[0].url)
        assertNull(p.data.nextOffset)

        val ds = Budget.parseHgabDistricts(
            """{"meta":{},"disclaimers":[],"data":{"total":1,"districts":[{"id":"abra-lone","label":"Abra (lone)","region":"CAR","attribution":{"code":"A","label":"Lone","meaning":"x"},
               "representative":{"name":"JB Bernos","seat":"Abra","status":"seated"},"offices":[{"id":"o1","name":"Abra District Engineering Office","tier_text":"serves one"}],
               "headline":{"fy2026_gaa_php":1,"fy2027_nep_php":2,"fy2027_hgab3_php":3,"shared_office_total":false},"fy2027_vs_proposal":{"nep_php":2,"hgab3_php":3,"delta_php":1,"offices":1}}],"next_offset":50}}""",
        )
        assertEquals("JB Bernos", ds.data.districts[0].representative!!.name)
        assertEquals(50, ds.data.nextOffset)
    }

    @Test
    fun parsesHearings() {
        val list = Budget.parseHearings(
            """{"meta":{},"data":[{"video_id":"abc123XYZ_0","title":"DOH budget hearing","agency":"DOH","fiscal_year":"2027","hearing_date":"2026-08-20T02:00:00Z","duration_seconds":3600,"length_text":"1:00:00","youtube_url":"https://www.youtube.com/watch?v=abc123XYZ_0","has_transcript":true,"has_record":true,"topic_count":4,"status":"ok","links":{}}]}""",
        )
        assertEquals("DOH", list[0].agency)
        assertEquals("Aug 20, 2026", Budget.shortDate(list[0].date))
        val r = Budget.parseHearingTopics(
            """{"meta":{"video_id":"abc123XYZ_0","title":"DOH budget hearing","agency":"DOH","hearing_date":"2026-08-20"},"data":[{"video_id":"abc123XYZ_0","index":0,"topic":"Vaccines","status":"resolved","summary":"s","question":"q","agency_position":"a","outcome":"o","first_seconds":12,"timestamp":"0:12","url":"https://youtu.be/abc?t=12","timeline_sections":[1],"positions":[{"who":"Rep. X","position":"for"}],"figures":[{"text":"P1B","seconds":30}],"actions":[],"moment_count":1,"thread":[{"seconds":12,"timestamp":"0:12","speaker":"Rep. X","side":"member","kind":"question","said":"Why?","url":"https://youtu.be/abc?t=12"}]}]}""",
        )
        assertEquals("DOH budget hearing", r.title)
        assertEquals("Why?", r.topics[0].thread[0].said)
        assertEquals("Rep. X", r.topics[0].positions[0].who)
    }
}
