package io.github.redelpedron.bettergovlite.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.LocalDate

/** The bundled data Home previews: next holiday and the emergency hotlines. */
class HomeDataTest {

    @Test
    fun `next holiday is the first day off on or after today`() {
        val file = Holidays.parse(File("src/main/assets/${Holidays.ASSET}").readText())
        val (h, date) = Holidays.next(file, LocalDate.of(2026, 1, 1))!!
        assertEquals(LocalDate.of(2026, 1, 1), date)
        assertEquals("New Year's Day", h.name)
        val (_, later) = Holidays.next(file, LocalDate.of(2026, 1, 2))!!
        assertTrue(later.isAfter(LocalDate.of(2026, 1, 1)))
    }

    @Test
    fun `there are emergency hotlines to show`() {
        val essentials = Hotlines.essentials(Hotlines.parse(File("src/main/assets/${Hotlines.ASSET}").readText()))
        assertEquals("National Emergency Hotline", essentials.first().hotline.name)
        assertEquals(5, essentials.size)
        assertTrue(essentials.all { e -> e.hotline.numbers.firstOrNull()?.let(Hotlines::action) != null })
    }
}
