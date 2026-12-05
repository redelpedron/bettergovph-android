package io.github.redelpedron.bettergovlite.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class PhilippinesTest {

    private fun read(name: String) = File("src/main/assets/${Philippines.DIR}/$name").readText()
    private val data = Philippines.parse(read("about-philippines.json"), read("philippines.json"))

    @Test
    fun `about and history parse in the site's order`() {
        assertEquals("About the Philippines", data.about.hero.title)
        assertEquals(listOf("islands", "population", "area", "languages"), data.about.factbox.items.keys.toList())
        assertEquals(6, data.history.eras.size)
        assertEquals(17, data.history.entries.size)
        // Every entry sits under an era and cites sources that exist.
        assertEquals(17, data.history.eras.sumOf { data.entries(it).size })
        assertTrue(data.history.entries.flatMap { it.sources }.all { it in data.historySources })
    }

    @Test
    fun `regions and culture lists are complete`() {
        assertEquals(listOf("Luzon", "Visayas", "Mindanao"), data.regionGroups.keys.toList())
        assertEquals(18, data.regionGroups.values.sumOf { it.size })
        assertEquals(4, data.quickFacts.size)
        assertEquals("18 Administrative Regions", data.quickFacts.first().value)
        assertEquals(10, data.culture.languages.size)
        assertTrue(data.culture.languages.all { it.size == 2 })
        assertEquals("Sinulog", data.culture.festivals.first().name)
        assertEquals("Adobo", data.culture.foods.first().first())
    }
}
