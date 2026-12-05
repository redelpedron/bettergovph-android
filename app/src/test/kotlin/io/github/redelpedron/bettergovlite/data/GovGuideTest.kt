package io.github.redelpedron.bettergovlite.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class GovGuideTest {
    private fun read(name: String) = File("src/main/assets/${GovGuide.DIR}/$name").readText()
    private val data = GovGuide.parse(read("overview.json"), read("salary-schedule.json"), read("plantilla-positions.json"))

    @Test fun overviewHasTheThreeBranchesAndCommissions() {
        assertEquals(listOf("Executive", "Legislative", "Judicial"), data.overview.branches.map { it.title })
        assertEquals(listOf("CSC", "COMELEC", "COA"), data.overview.commissions.map { it.acronym })
        assertEquals(5, data.overview.localCounts.size)
    }

    @Test fun everyLinkOpensADirectorySection() {
        val sections = setOf("executive", "congress", "courts", "constitutional", "lgu", "departments", "diplomatic")
        (data.overview.branches.map { it.href } + data.overview.commissions.map { it.href }).forEach {
            val id = GovGuide.sectionFor(it)
            assertNotNull(it, id)
            assertTrue(it, id in sections)
        }
    }

    @Test fun salaryGradesTopDownWithExamples() {
        assertEquals((33 downTo 1).toList(), data.grades.map { it.grade })
        assertEquals("President", data.grades.first().examples)
        assertEquals(8, data.grades.last().steps.size)
        assertTrue(data.highest > data.lowest)
        // SG 33 has only two steps; the rest are blanks, not zeros.
        assertEquals(2, data.grades.first().steps.filterNotNull().size)
    }
}
