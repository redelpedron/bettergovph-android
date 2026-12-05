package io.github.redelpedron.bettergovlite.data

import io.github.redelpedron.bettergovlite.data.Markdown.Block
import io.github.redelpedron.bettergovlite.data.Markdown.Span
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class GuidesTest {

    private val dir = File("src/main/assets/${Guides.DIR}")

    @Test
    fun `inline bold, escaped citation links and bold links`() {
        assertEquals(
            listOf(Span("Book at "), Span("passport.gov.ph", url = "https://passport.gov.ph/"), Span(". "), Span("[1]", url = "https://x/")),
            Markdown.inline("Book at [passport.gov.ph](https://passport.gov.ph/). [\\[1\\]](https://x/)"),
        )
        assertEquals(listOf(Span("New adults:", bold = true), Span(" bring IDs")), Markdown.inline("**New adults:** bring IDs"))
    }

    @Test
    fun `blocks cover quote, checklist, steps and tables`() {
        val blocks = Markdown.parse(
            """
            > **Who:** you
            >
            > **Cost:** ₱950
            ## Steps
            - [ ] Bring ID
            2. Pay
            | Situation | Form |
            | --- | --- |
            | Employee | 1902 |
            """.trimIndent(),
        )
        assertEquals(2, (blocks[0] as Block.Quote).paragraphs.size)
        assertEquals(Block.Heading(2, listOf(Span("Steps"))), blocks[1])
        assertEquals(Markdown.Marker.Check, (blocks[2] as Block.ListItem).marker)
        assertEquals(2, (blocks[3] as Block.ListItem).number)
        val table = blocks[4] as Block.Table
        assertEquals(1, table.rows.size)
        assertEquals("1902", table.rows[0][1].single().text)
    }

    @Test
    fun `every bundled guide in the manifest parses with steps`() {
        val guides = Guides.parseManifest(File(dir, "manifest.json").readText())
        assertEquals(19, guides.size)
        guides.forEach { g ->
            val blocks = Markdown.parse(File(dir, "${g.id}.md").readText())
            assertTrue("${g.id} has no heading", blocks.any { it is Block.Heading })
            assertTrue("${g.id} leaks markdown", blocks.none { it is Block.Paragraph && it.text.any { s -> "**" in s.text } })
        }
    }
}
