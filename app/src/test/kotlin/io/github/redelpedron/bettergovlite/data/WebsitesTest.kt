package io.github.redelpedron.bettergovlite.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class WebsitesTest {
    private val sites = Websites.parse(File("src/main/assets/${Websites.ASSET}").readText())

    @Test fun readsEveryAgency() {
        assertTrue(sites.size > 700)
        assertTrue(sites.any { it.type == "departments" })
        assertEquals(sites.size, sites.map { it.slug + it.type }.toSet().size)
    }

    @Test fun linksGetASchemeLikeTheSite() {
        assertEquals("https://www.acpc.gov.ph", Websites.url("www.acpc.gov.ph"))
        assertEquals("http://x.gov.ph", Websites.url("http://x.gov.ph"))
        assertNull(Websites.url(" "))
    }

    @Test fun typeLabelsFollowTheSite() {
        assertEquals("Constitutional / SUC", Websites.typeLabel("constitutional"))
        assertEquals("unknown type", Websites.typeLabel("unknown-type"))
    }
}
