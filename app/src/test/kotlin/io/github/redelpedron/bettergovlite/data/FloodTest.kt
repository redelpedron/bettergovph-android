package io.github.redelpedron.bettergovlite.data

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class FloodTest {

    private val lookups = Flood.parseLookups { File("src/main/assets/${Flood.DIR}/$it").readText() }

    @Test
    fun `filter string matches the site's`() {
        val f = Flood.Filters()
            .with(Flood.Field.Year, "2024")
            .with(Flood.Field.Province, "ABRA")
            .with(Flood.Field.Region, "Cordillera Administrative Region")
            .with(Flood.Field.TypeOfWork, "Construction of \"Dike\"")
        // Picking a region clears the province, as on the site.
        assertEquals(
            "type = \"flood_control\" AND FundingYear = 2024 AND Region = \"Cordillera Administrative Region\"" +
                " AND TypeofWork = \"Construction of \\\"Dike\\\"\"",
            f.toFilter(),
        )
        assertEquals("type = \"flood_control\"", f.with(Flood.Field.Year, null).with(Flood.Field.Region, null)
            .with(Flood.Field.TypeOfWork, "").toFilter())
    }

    @Test
    fun `lookups give the unfiltered totals and provinces by region`() {
        val st = lookups.defaultStats
        assertEquals(9855, st.totalProjects)
        assertEquals(2409, st.uniqueContractors)
        assertEquals(10, st.byRegion.size)
        assertTrue(st.byYear.zipWithNext().all { (a, b) -> a.value < b.value })
        val cordillera = lookups.options(Flood.Field.Province, Flood.Filters().with(Flood.Field.Region, "Cordillera Administrative Region"))
        assertTrue(cordillera.isNotEmpty() && cordillera.all { it.regCode == "14" })
        val ncr = lookups.options(Flood.Field.Province, Flood.Filters().with(Flood.Field.Region, "National Capital Region"))
        assertEquals("CITY OF MANILA", ncr.first().value)
        assertTrue(ncr.any { it.value == "QUEZON CITY" })
    }

    @Test
    fun `filtered stats are summed from hits`() {
        val hits = Json.parseToJsonElement(
            """[{"ContractCost":"100.5","Contractor":"A","Region":"R1","TypeofWork":"T","InfraYear":"2023"},
                {"ContractCost":200,"Contractor":"A","Region":"R2","TypeofWork":"T","InfraYear":"2024"},
                {"ContractCost":null,"Contractor":"B","Region":"R1","InfraYear":"2024"}]""",
        ).jsonArray.map { it.jsonObject }
        val st = Flood.aggregate(hits, totalHits = 3)
        assertEquals(300.5, st.totalCost, 0.001)
        assertEquals(2, st.uniqueContractors)
        assertEquals(listOf("2023", "2024"), st.byYear.map { it.value })
        assertEquals(Flood.Count("A", 2), st.topContractors.first())
        assertEquals(300.5, Flood.contractorTotals(hits).first().second, 0.001)
    }

    @Test
    fun `stats say when they were summed from only part of the matches`() {
        val hits = Json.parseToJsonElement("""[{"ContractCost":1,"Contractor":"A"}]""").jsonArray.map { it.jsonObject }
        assertFalse(Flood.aggregate(hits, totalHits = 1).partial)
        val st = Flood.aggregate(hits, totalHits = 5000)
        assertTrue(st.partial)
        assertEquals(1, st.counted)
    }

    @Test
    fun `contractor slug follows the site`() {
        assertEquals("alpha-omega-gen-contractor-development-corp", Flood.slug("ALPHA & OMEGA GEN. CONTRACTOR & DEVELOPMENT CORP."))
    }
}
