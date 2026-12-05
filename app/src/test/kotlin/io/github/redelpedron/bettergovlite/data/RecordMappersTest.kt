package io.github.redelpedron.bettergovlite.data

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RecordMappersTest {

    private fun hit(json: String): JsonObject = Json.parseToJsonElement(json).jsonObject

    @Test
    fun `department keeps trunkline, website and address`() {
        val e = RecordMappers.directory(
            hit(
                """{"office_name":"Department of Health","type":"directory_item",
                   "trunkline":"(02) 8651-7800; 1555","website":"doh.gov.ph","address":"San Lazaro, Manila"}""",
            ),
        )!!
        assertEquals("Department of Health", e.title)
        assertEquals(listOf("(02) 8651-7800", "1555"), e.phones)
        assertEquals("https://doh.gov.ph", e.website)
        assertEquals("San Lazaro, Manila", e.address)
    }

    @Test
    fun `house member reads contact object and district`() {
        val e = RecordMappers.directory(
            hit(
                """{"name":"CRUZ, JUAN","type":"directory_item","district":"1st District",
                   "contact":{"phone":"8931-5001","email":"juan@house.gov.ph"}}""",
            ),
        )!!
        assertEquals(listOf("8931-5001"), e.phones)
        assertEquals("juan@house.gov.ph", e.email)
        assertEquals("District representative · 1st District", e.kind)
    }

    @Test
    fun `flood project joins location and reads numeric cost`() {
        val p = RecordMappers.floodProject(
            hit(
                """{"GlobalID":"g1","ProjectDescription":"Construction of Flood Wall",
                   "Municipality":"Calumpit","Province":"Bulacan","Region":"Region III",
                   "Contractor":"ACME","ContractCost":96500000.5,"InfraYear":"2024"}""",
            ),
        )!!
        assertEquals("Calumpit, Bulacan, Region III", p.location)
        assertEquals(96500000.5, p.cost!!, 0.001)
        assertEquals("2024", p.year)
    }

    @Test
    fun `flood project without description is dropped`() {
        assertNull(RecordMappers.floodProject(hit("""{"GlobalID":"x"}""")))
    }
}
