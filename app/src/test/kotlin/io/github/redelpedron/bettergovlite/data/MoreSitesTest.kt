package io.github.redelpedron.bettergovlite.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MoreSitesTest {
    @Test
    fun `every link is an https page on a bettergov_ph site`() {
        val urls = MoreSites.ALL.flatMap { s -> s.topics.map { s.url(it) } }
        assertTrue(urls.isNotEmpty())
        urls.forEach { assertTrue(it, Regex("""^https://[a-z0-9-]+\.bettergov\.ph/[^\s]*$""").matches(it)) }
        assertEquals("links are unique", urls.size, urls.toSet().size)
        assertEquals("https://visualizations.bettergov.ph/flood-control",
            MoreSites.VISUALIZATIONS.url(MoreSites.VISUALIZATIONS.topics.first { it.path == "/flood-control" }))
    }

    @Test
    fun `site ids are unique and every topic has words`() {
        assertEquals(MoreSites.ALL.size, MoreSites.ALL.map { it.id }.toSet().size)
        MoreSites.ALL.flatMap { it.topics }.forEach { assertTrue(it.title.isNotBlank() && it.blurb.isNotBlank()) }
    }

    @Test
    fun `dynasties come before the longer visualizations list`() {
        assertEquals(listOf("dynasties", "visualizations"), MoreSites.ALL.map { it.id })
    }
}
