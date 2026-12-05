package io.github.redelpedron.bettergovlite.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class UpdatesTest {

    private fun release(tag: String, vararg assets: String, prerelease: Boolean = false) = Updates.parseRelease(
        """{"tag_name":"$tag","name":"x","body":"notes","html_url":"https://github.com/r/r/releases/tag/$tag",
           "draft":false,"prerelease":$prerelease,"extra":1,
           "assets":[${assets.joinToString(",") { """{"name":"$it","browser_download_url":"https://e/$it","size":10}""" }}]}""",
    )

    @Test
    fun `versions compare by number and builds between releases are not older`() {
        assertTrue(Updates.isNewer("1.0.1", "1.0.0"))
        assertTrue(Updates.isNewer("1.10.0", "1.9.9"))
        assertTrue(Updates.isNewer("1.0.0", "0.0.0-abc1234"))
        assertFalse(Updates.isNewer("1.0.0", "1.0.0"))
        assertFalse(Updates.isNewer("1.0.0", "1.0.0-3-gabc1234"))
        assertFalse(Updates.isNewer("0.9.0", "1.0.0"))
    }

    @Test
    fun `offer picks the versioned apk and skips pre-releases`() {
        val r = release("v1.2.0", "BetterGovPH-lite.apk", "BetterGovPH-lite-1.2.0.apk")
        assertEquals("BetterGovPH-lite-1.2.0.apk", Updates.offer(r, "1.1.0")!!.apk!!.name)
        assertNull(Updates.offer(r, "1.2.0"))
        assertNull(Updates.offer(release("v2.0.0", "a.apk", prerelease = true), "1.0.0"))
        assertNull(Updates.offer(release("v2.0.0", "notes.txt"), "1.0.0"))
    }

    @Test
    fun `the real 1_3_0 release, with two apks, is offered to 1_2_0`() {
        // GitHub's answer for v1.3.0 as published (author fields removed).
        val r = Updates.parseRelease(File("src/test/resources/updates/release-v1.3.0.json").readText())
        assertEquals(2, r.assets.size)
        val offer = Updates.offer(r, "1.2.0")!!
        assertEquals("1.3.0", offer.version)
        assertEquals("BetterGovPH-lite-1.3.0.apk", offer.apk!!.name)
        assertNull(Updates.offer(r, "1.3.0"))
    }

    @Test
    fun `the release page redirect names the latest tag`() {
        val base = "https://github.com/${Updates.REPO}/releases"
        assertEquals("v1.3.1", Updates.tagFromRedirect("$base/tag/v1.3.1"))
        assertEquals("v2.0.0", Updates.tagFromRedirect("$base/tag/v2.0.0 "))
        // No release yet: GitHub sends the releases list instead.
        assertNull(Updates.tagFromRedirect(base))
        assertNull(Updates.tagFromRedirect("https://github.com/login"))
        assertNull(Updates.tagFromRedirect(null))
    }

    @Test
    fun `a release known only by its tag offers the versioned apk`() {
        val r = Updates.releaseFromTag("v1.3.1")
        val offer = Updates.offer(r, "1.3.0")!!
        assertEquals("BetterGovPH-lite-1.3.1.apk", offer.apk!!.name)
        assertEquals(
            "https://github.com/${Updates.REPO}/releases/download/v1.3.1/BetterGovPH-lite-1.3.1.apk",
            offer.apk!!.url,
        )
        assertEquals(0L, offer.apk!!.size)
        assertNull(Updates.offer(r, "1.3.1"))
    }

    @Test
    fun `bundled changelog has a section per version`() {
        val log = File("src/main/assets/${Updates.CHANGELOG_ASSET}").readText()
        val notes = Updates.section(log, "1.0.0")!!
        assertTrue(notes.startsWith("First release"))
        assertFalse(notes.contains("## "))
        assertNull(Updates.section(log, "9.9.9"))
        assertEquals("b", Updates.section("## [1.1.0] - 2027\nb\n## 1.0.0\na", "1.1.0"))
    }
}
