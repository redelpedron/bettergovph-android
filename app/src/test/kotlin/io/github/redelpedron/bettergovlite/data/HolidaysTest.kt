package io.github.redelpedron.bettergovlite.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.LocalDate

class HolidaysTest {

    private val file = Holidays.parse(File("src/main/assets/${Holidays.ASSET}").readText())

    @Test
    fun `bundled holidays parse with valid dates in their own year`() {
        assertEquals(listOf(2025, 2026, 2027), file.years.map { it.year })
        file.years.forEach { y ->
            y.holidays.forEach { h -> assertEquals(y.year, LocalDate.parse(h.date).year) }
        }
        assertTrue(file.typeLabels.keys.containsAll(file.years.flatMap { y -> y.holidays.map { it.type } }))
    }

    @Test
    fun `new year is a regular day off`() {
        val ny = file.years.first { it.year == 2026 }.holidays.first()
        assertEquals("New Year's Day", ny.name)
        assertTrue(Holidays.isDayOff(ny))
    }
}
