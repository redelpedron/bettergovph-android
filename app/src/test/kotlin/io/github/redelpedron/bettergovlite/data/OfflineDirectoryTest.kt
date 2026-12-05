package io.github.redelpedron.bettergovlite.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class OfflineDirectoryTest {

    private val root = File("src/main/assets/${OfflineDirectory.DIR}")
    private val sections = OfflineDirectory.load(
        read = { File(root, it).readText() },
        lguFiles = File(root, "lgu").list()!!.filter { it.endsWith(".json") },
    )

    @Test
    fun `every section has titled records`() {
        sections.forEach { s -> assertTrue("${s.id} is empty", s.records.isNotEmpty()) }
        val counts = sections.associate { it.id to it.records.size }
        assertEquals(23, counts["departments"])
        assertEquals(255, counts["house"])
        assertEquals(70 + 139 + 18, counts["diplomatic"])
    }

    @Test
    fun `department keeps secretary with role, phones and groups`() {
        val dbm = sections.first { it.id == "departments" }.records.first { "BUDGET" in it.title }
        val item = dbm.item
        val trunk = item.fields.first { it.label == "Trunkline" }
        assertEquals(DirField.Kind.Phone, trunk.kind)
        assertEquals(listOf("(632) 8657-3300" to "0286573300"), trunk.dialable)
        val secretary = item.groups.first { it.label == "Secretary" }.items.single()
        assertEquals("Acting Secretary", secretary.fields.first { it.kind == DirField.Kind.Role }.value)
        // "loc. 2601, 3310; 8735-4936 F": an extension and a fax, nothing to dial.
        assertTrue(secretary.fields.first { it.kind == DirField.Kind.Phone }.dialable.isEmpty())
        assertTrue(item.groups.any { it.label == "Regional offices" })
    }

    @Test
    fun `search text reaches nested people and municipalities`() {
        val lgu = sections.first { it.id == "lgu" }
        assertTrue(lgu.records.any { "baler" in it.searchText })
    }
}
