package io.github.redelpedron.bettergovlite.data

import org.junit.Assert.assertEquals
import org.junit.Test

class SavedItemsTest {
    private val a = SavedItem.hotline(Hotline("National Emergency Hotline", numbers = listOf("911")))
    private val b = SavedItem(SavedItem.Kind.Guide, "passport", "Passport renewal")

    @Test
    fun `toggle adds newest first and removes`() {
        val two = SavedItems.toggled(SavedItems.toggled(emptyList(), a), b)
        assertEquals(listOf(b, a), two)
        assertEquals(listOf(a), SavedItems.toggled(two, b))
    }

    @Test
    fun `round trip and bad text`() {
        assertEquals(listOf(a, b), SavedItems.decode(SavedItems.encode(listOf(a, b))))
        assertEquals(emptyList<SavedItem>(), SavedItems.decode("not json"))
        assertEquals("tel:911", a.uri)
    }
}
