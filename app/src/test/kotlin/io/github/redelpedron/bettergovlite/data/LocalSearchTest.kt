package io.github.redelpedron.bettergovlite.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalSearchTest {

    private val search = LocalSearch(
        hotlines = listOf(
            Hotlines.Entry(Hotlines.Group.entries.first(), Hotline("National Emergency Hotline", numbers = listOf("911"), description = "Police, fire and ambulance")),
        ),
        directory = listOf(
            OfflineDirectory.Section(
                "executive", "Executive",
                listOf(
                    OfflineDirectory.Record("dfa", "Department of Foreign Affairs", "Passports", DirItem(null, emptyList(), emptyList()), "department of foreign affairs\npassports"),
                    OfflineDirectory.Record("dof", "Department of Finance", null, DirItem(null, emptyList(), emptyList()), "department of finance"),
                ),
            ),
        ),
        guides = listOf(Guide("passport", "Passport renewal", agency = "DFA", lede = "Renew your passport")),
        holidays = HolidayFile("2026-01-01", listOf(HolidayYear(2026, holidays = listOf(Holiday("2026-12-25", "Christmas Day", "regular"))))),
    )

    @Test
    fun `short queries find nothing`() {
        assertTrue(search.search("a").isEmpty)
    }

    @Test
    fun `every word must match`() {
        val hits = search.search("department finance").hits.getValue(LocalSearch.Kind.Office)
        assertEquals(listOf("Department of Finance"), hits.map { it.title })
    }

    @Test
    fun `finds across kinds`() {
        val r = search.search("passport")
        assertEquals(1, r.hits.getValue(LocalSearch.Kind.Guide).size)
        assertEquals(1, r.hits.getValue(LocalSearch.Kind.Office).size)
        assertEquals("Department of Foreign Affairs", r.hits.getValue(LocalSearch.Kind.Office).first().title)
    }

    @Test
    fun `numbers and holidays match`() {
        assertEquals("National Emergency Hotline", search.search("911").hits.getValue(LocalSearch.Kind.Hotline).single().title)
        assertEquals(LocalSearch.Target.Holiday("2026-12-25"), search.search("christmas").hits.getValue(LocalSearch.Kind.Holiday).single().target)
    }

    @Test
    fun `title matches rank first`() {
        val hits = search.search("foreign").hits.getValue(LocalSearch.Kind.Office)
        assertEquals("Department of Foreign Affairs", hits.first().title)
    }
}

class RecentSearchesTest {
    @Test
    fun `newest first, no repeats, capped`() {
        var list = emptyList<String>()
        (1..10).forEach { list = RecentSearches.with(list, "query $it") }
        list = RecentSearches.with(list, "  QUERY  9 ")
        assertEquals(RecentSearches.MAX, list.size)
        assertEquals(listOf("QUERY 9", "query 10", "query 8"), list.take(3))
    }

    @Test
    fun `short queries are not kept`() {
        assertEquals(emptyList<String>(), RecentSearches.with(emptyList(), " a "))
    }
}
