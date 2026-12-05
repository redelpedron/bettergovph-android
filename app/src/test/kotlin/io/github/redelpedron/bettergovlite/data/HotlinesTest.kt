package io.github.redelpedron.bettergovlite.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class HotlinesTest {

    @Test
    fun `dials only the main number`() {
        assertEquals("0289115061", Hotlines.dialable("(02) 8911-5061 to 65 local 100"))
        assertEquals("117", Hotlines.dialable("117 (Emergency Hotline)"))
        assertEquals("09178475757", Hotlines.dialable("0917-847-5757 (Text Hotline)"))
        assertEquals("911", Hotlines.dialable("911"))
        assertEquals("+6328123456", Hotlines.dialable("+63 2 8123 456"))
    }

    @Test
    fun `text numbers open messages`() {
        assertEquals(Hotlines.Action("sms:2600?body=LTOHELP", true), Hotlines.action("Text LTOHELP to 2600 (All networks)"))
        assertEquals(Hotlines.Action("sms:09178475757", true), Hotlines.action("0917-847-5757 (Text Hotline)"))
        assertEquals(Hotlines.Action("tel:911", false), Hotlines.action("911"))
    }

    @Test
    fun `bundled file parses into every group with dialable numbers`() {
        val text = File("src/main/assets/${Hotlines.ASSET}").readText()
        val entries = Hotlines.parse(text)
        assertEquals("911", entries.first().hotline.numbers.first())
        assertEquals(Hotlines.Group.entries.toSet(), entries.map { it.group }.toSet())
        entries.flatMap { it.hotline.numbers }.forEach {
            assertTrue("no action for: $it", Hotlines.action(it) != null)
        }
    }
}
