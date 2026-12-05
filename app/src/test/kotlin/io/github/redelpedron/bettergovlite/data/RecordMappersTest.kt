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
