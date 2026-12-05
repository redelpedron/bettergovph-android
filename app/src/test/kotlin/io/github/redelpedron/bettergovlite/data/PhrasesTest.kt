package io.github.redelpedron.bettergovlite.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class PhrasesTest {
    private val data = Phrases.parse(File("src/main/assets/${Phrases.ASSET}").readText())

    @Test fun readsTheNineTopics() {
        assertEquals(9, data.size)
        assertEquals("Greetings", data.first().category)
        assertTrue(data.all { c -> c.phrases.isNotEmpty() && c.phrases.all { it.tagalog.isNotBlank() && it.visaya.isNotBlank() } })
    }

    @Test fun foreignLanguagePicksTheRightColumn() {
        val hello = data.first().phrases.first()
        assertEquals("Hello", hello.english)
        assertNull(hello.foreign(Phrases.Lang.English))
        assertTrue(hello.foreign(Phrases.Lang.Japanese)!!.contains("Konnichiwa"))
    }
}
