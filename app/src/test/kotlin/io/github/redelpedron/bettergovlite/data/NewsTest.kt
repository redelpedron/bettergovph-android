package io.github.redelpedron.bettergovlite.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class NewsTest {

    // Shape taken from BetterGov.ph's own news tests (src/lib/__tests__/news.test.ts).
    private val list = """
        {"status":200,"message":"OK","data":{"news":[
          {"id":6078,"description":"Gov’t offices in NCR to implement alternative work",
           "image":"https://egov-cdn.e.gov.ph/file/core_assets/x.jpeg","category_id":1,
           "redirect_url":"https://e.gov.ph/news","author":"PCO","avatar":null,
           "publisher":{"id":1,"name":"PCO","photo":null},"featured":0,"video_url":null,
           "publish_date":"Aug 14, 2026 12:00:00 AM","created_at":"Aug 14, 2026 04:51:05 PM",
           "date_diff_human":"3 days ago"},
          {"id":6077,"description":"Memorandum Circular No. 126 s. 2026","image":null,"category_id":6,
           "redirect_url":null,"author":"PCO","avatar":null,"publisher":null,"featured":1,
           "video_url":null,"publish_date":null,"created_at":"Aug 14, 2026 04:50:16 PM",
           "date_diff_human":"3 days ago"}],
         "meta":{"pagination":{"total":6040,"count":2,"per_page":12,"current_page":1,"total_pages":504}}}}
    """.trimIndent()

    @Test
    fun `list parses items, categories and pages`() {
        val page = News.parseList(list)
        assertEquals(504, page.totalPages)
        assertEquals(6040, page.total)
        val (a, b) = page.items
        assertEquals("Gov’t offices in NCR to implement alternative work", a.title)
        assertEquals("News", News.category(a.categoryId).label)
        assertEquals("Circular", News.category(b.categoryId).label)
        assertEquals("Update", News.category(99).label)
        assertEquals(LocalDate.of(2026, 8, 14), b.date)
        assertEquals("PCO", b.source)
        assertEquals("https://ws.e.gov.ph/pub/news?page=2&per_page=12&category_id=6", News.listUrl(2, 6))
    }

    @Test
    fun `dates keep the day sent`() {
        assertEquals(LocalDate.of(2026, 8, 14), News.parseDate("Aug 14, 2026 12:00:00 AM"))
        assertEquals(LocalDate.of(2026, 1, 2), News.parseDate("January 2, 2026"))
        assertNull(News.parseDate("2026-08-14"))
    }

    @Test
    fun `missing article reads as null`() {
        assertNull(News.parseDetail("""{"status":404,"message":"Not found","data":null}"""))
        assertEquals(5, News.parseDetail("""{"data":{"id":5,"description":"x","body":"<p>Hi</p>"}}""")!!.id)
    }

    @Test
    fun `clean-up drops share widgets, related rail and scripts but keeps downloads`() {
        val html = """
            <p>Intro</p><div class="sharedaddy sd-sharing"><div><a href="x">Share</a></div></div>
            <script>alert(1)</script><div class="related-news"><ul><li><div>Other</div></li></ul></div>
            <ul class="download-media"><li><a href="https://e.gov.ph/a.pdf">Download</a></li></ul><p>End</p>
        """.trimIndent()
        val out = News.cleanHtml(html)
        assertFalse(out.contains("Share"))
        assertFalse(out.contains("Other"))
        assertFalse(out.contains("alert"))
        assertTrue(out.contains("a.pdf"))
        assertTrue(out.endsWith("<p>End</p>"))
        assertEquals(1, News.readingMinutes(out))
    }
}
