package io.github.redelpedron.bettergovlite.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.LocalDate

class HomeDataTest {
    @Test
    fun trendingParsesAndPointsAtBundledGuides() {
        val t = Trending.parse(File("src/main/assets/${Trending.ASSET}").readText())
        LocalDate.parse(t.asOf)
        val guides = Guides.parseManifest(File("src/main/assets/${Guides.DIR}/manifest.json").readText()).map { it.id }.toSet()
        val linked = listOfNotNull(t.featured.guide) + t.cards.mapNotNull { it.guide } + t.also.mapNotNull { it.guide }
        assertTrue(linked.isNotEmpty())
        linked.forEach { assertTrue("guide $it is bundled", it in guides) }
    }

    @Test
    fun upcomingHolidaysAreSortedDaysOff() {
        val file = Holidays.parse(File("src/main/assets/${Holidays.ASSET}").readText())
        val today = LocalDate.of(2026, 12, 5)
        val next = Holidays.upcoming(file, today, 4)
        assertEquals(4, next.size)
        assertEquals(next.sortedBy { it.date }, next)
        assertTrue(next.all { !it.date.isBefore(today) && Holidays.isDayOff(it.holiday) })
    }
}
