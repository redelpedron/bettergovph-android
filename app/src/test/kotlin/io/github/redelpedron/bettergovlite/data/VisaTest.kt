package io.github.redelpedron.bettergovlite.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class VisaTest {

    private fun read(name: String) = File("src/main/assets/${Visa.DIR}/$name").readText()
    private val data = Visa.parse(read("philippines_visa_policy.json"), read("philippines_visa_types.json"))

    @Test
    fun `countries map to the same statuses as the site`() {
        val byName = data.countries.associateBy { it.name }
        assertEquals(Visa.Status.VisaFree, byName.getValue("Japan").status)
        assertEquals("30 days", byName.getValue("Japan").duration)
        assertEquals("59 days", byName.getValue("Brazil").duration)
        assertEquals(Visa.Status.Special, byName.getValue("India").status)
        assertTrue(byName.getValue("India").policy!!.fields.any { it.label == "Requirements" })
        assertEquals(Visa.Status.VisaRequired, byName.getValue("Nigeria").status)
        assertNull(byName.getValue("Nigeria").policy)
        // 157 distinct visa-free names (Brazil and Israel are in both lists), India, China, 29 visa-required.
        assertEquals(157 + 2 + 29, data.countries.size)
        assertEquals(listOf("Brazil"), Visa.filter(data.countries, " braz").map { it.name })
    }

    @Test
    fun `policies keep their text but not the country lists`() {
        assertEquals(6, data.policies.size)
        assertEquals("MECO ETA Holders", data.policies.last().title)
        assertTrue(data.policies.none { p -> p.fields.any { it.label == "Countries" } })
        assertEquals(2, data.policies.first { it.title!!.startsWith("Visa Policy for Hong Kong") }.groups.single().items.size)
        assertTrue(data.requiredUrl!!.startsWith("https://evisa.gov.ph"))
    }

    @Test
    fun `visa types read as named items with requirements and a link`() {
        assertEquals(listOf("immigrant", "non-immigrant", "special", "permits").size, data.categories.size)
        assertEquals(23, data.categories.sumOf { it.types.size })
        val first = data.categories.first().types.first()
        assertEquals("Immigrant Visa by Marriage (13A)", first.title)
        assertTrue(first.fields.any { it.label == "Minimum requirements" && it.kind == DirField.Kind.Bullets })
        assertTrue(first.fields.any { it.kind == DirField.Kind.Web })
    }
}
