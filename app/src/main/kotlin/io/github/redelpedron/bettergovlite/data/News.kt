package io.github.redelpedron.bettergovlite.data

import kotlinx.serialization.Serializable
import kotlinx.serialization.SerialName
import kotlinx.serialization.json.Json
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * bettergov.ph/news, which reads the public e.gov.ph news feed
 * ([API]). The app calls the same feed with the same parameters and keeps
 * BetterGov.ph's category labels and clean-up rules (src/lib/news.ts, MIT).
 */
object News {
    const val API = "https://ws.e.gov.ph/pub/news"
    const val PER_PAGE = 12

    data class Category(val id: Int, val label: String)

    /** The feed only gives ids; ids 2 to 4 are BetterGov.ph's best reading of the content. */
    val categories = listOf(
        Category(1, "News"),
        Category(6, "Circular"),
        Category(3, "Press Release"),
        Category(4, "Features"),
        Category(2, "Speeches"),
    )

    fun category(id: Int): Category = categories.firstOrNull { it.id == id } ?: Category(id, "Update")

    fun listUrl(page: Int, categoryId: Int?): String =
        "$API?page=${page.coerceAtLeast(1)}&per_page=$PER_PAGE" + (categoryId?.let { "&category_id=$it" } ?: "")

    fun articleUrl(id: Int): String = "$API/$id"

    @Serializable
    data class Publisher(val name: String? = null)

    /** The wire item. `description` holds the headline; that is the feed's naming. */
    @Serializable
    data class Item(
        val id: Int,
        val description: String? = null,
        val image: String? = null,
        @SerialName("category_id") val categoryId: Int = 0,
        @SerialName("redirect_url") val redirectUrl: String? = null,
        val author: String? = null,
        val publisher: Publisher? = null,
        @SerialName("video_url") val videoUrl: String? = null,
        @SerialName("publish_date") val publishDate: String? = null,
        @SerialName("created_at") val createdAt: String? = null,
        @SerialName("date_diff_human") val dateDiffHuman: String? = null,
        val body: String? = null,
    ) {
        val title: String get() = description.orEmpty().trim()
        val date: LocalDate? get() = parseDate(publishDate ?: createdAt)
        val source: String? get() = publisher?.name?.ifBlank { null } ?: author?.ifBlank { null }
    }

    @Serializable
    data class Pagination(
        val total: Int = 0,
        @SerialName("per_page") val perPage: Int = PER_PAGE,
        @SerialName("current_page") val currentPage: Int = 1,
        @SerialName("total_pages") val totalPages: Int = 0,
    )

    @Serializable private data class Meta(val pagination: Pagination = Pagination())
    @Serializable private data class ListData(val news: List<Item>, val meta: Meta = Meta())
    @Serializable private data class ListResponse(val data: ListData)
    @Serializable private data class DetailResponse(val data: Item? = null)

    data class Page(val items: List<Item>, val page: Int, val totalPages: Int, val total: Int)

    private val json = Json { ignoreUnknownKeys = true; explicitNulls = false; coerceInputValues = true }

    fun parseList(text: String): Page {
        val data = json.decodeFromString<ListResponse>(text).data
        val p = data.meta.pagination
        val pages = p.totalPages.takeIf { it > 0 }
            ?: ((p.total + p.perPage.coerceAtLeast(1) - 1) / p.perPage.coerceAtLeast(1)).coerceAtLeast(1)
        return Page(data.news, p.currentPage.coerceAtLeast(1), pages, p.total)
    }

    /** Null when the feed has no article with that id. */
    fun parseDetail(text: String): Item? = json.decodeFromString<DetailResponse>(text).data

    private val dateRe = Regex("""^([A-Za-z]{3,9})\s+(\d{1,2}),\s*(\d{4})""")
    private val months = listOf("jan", "feb", "mar", "apr", "may", "jun", "jul", "aug", "sep", "oct", "nov", "dec")

    /** "Aug 14, 2026 12:00:00 AM" to its calendar day, as sent (no time zone shift). */
    fun parseDate(value: String?): LocalDate? {
        val m = dateRe.find(value?.trim() ?: return null) ?: return null
        val month = months.indexOf(m.groupValues[1].take(3).lowercase()).takeIf { it >= 0 } ?: return null
        return runCatching { LocalDate.of(m.groupValues[3].toInt(), month + 1, m.groupValues[2].toInt()) }.getOrNull()
    }

    val dateFormat: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.US)

    // The source CMS's share widgets and related-articles rail (all links off to
    // pco.gov.ph), plus anything active. The download list stays: for a circular
    // that PDF is the item.
    private val junkClasses = listOf("addtoany_share_save_container", "a2a_kit", "sharedaddy", "related-news")
    private val junkTags = listOf("script", "style", "iframe", "form", "noscript")

    /** Removes the same junk as the site; the result is rendered by Compose's HTML subset, which runs nothing. */
    fun cleanHtml(html: String?): String {
        var s = html ?: return ""
        for (tag in junkTags) {
            s = s.replace(Regex("<$tag\\b[^>]*>.*?</$tag\\s*>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)), "")
            s = s.replace(Regex("<$tag\\b[^>]*/?>", RegexOption.IGNORE_CASE), "")
        }
        for (cls in junkClasses) s = removeByClass(s, cls)
        return s.trim()
    }

    /** Removes each element whose class list has [cls], with everything inside it (nesting aware). */
    internal fun removeByClass(html: String, cls: String): String {
        val open = Regex("""<([a-zA-Z][a-zA-Z0-9]*)\b[^>]*\bclass\s*=\s*["'][^"']*(?<![\w-])${Regex.escape(cls)}(?![\w-])[^"']*["'][^>]*>""")
        var s = html
        while (true) {
            val m = open.find(s) ?: return s
            val tag = m.groupValues[1]
            val tagRe = Regex("<(/?)$tag\\b[^>]*?(/?)>", RegexOption.IGNORE_CASE)
            var depth = 1
            var end = s.length
            if (m.value.endsWith("/>")) {
                end = m.range.last + 1
            } else {
                for (t in tagRe.findAll(s, m.range.last + 1)) {
                    if (t.groupValues[2] == "/") continue
                    depth += if (t.groupValues[1] == "/") -1 else 1
                    if (depth == 0) { end = t.range.last + 1; break }
                }
            }
            s = s.removeRange(m.range.first, end)
        }
    }

    /** One block of an article, to be laid out with its own spacing and style. */
    data class Block(val kind: Kind, val html: String, val number: Int = 0) {
        enum class Kind { Paragraph, Heading, Quote, Bullet, Numbered, Rule }
    }

    private val blockTag = Regex(
        "<(/?)(p|h[1-6]|li|blockquote|div|ul|ol|br|hr|figure|figcaption|table|tr|section|article)\\b[^>]*?/?>",
        RegexOption.IGNORE_CASE,
    )

    /**
     * Splits cleaned article HTML into blocks: paragraphs, headings, quotes, list
     * items and rules. Compose's HTML reader keeps only line breaks between
     * paragraphs, so the article screen lays blocks out itself, each with the
     * inline formatting (bold, italics, links) of its own HTML.
     */
    fun blocks(html: String): List<Block> {
        val out = mutableListOf<Block>()
        val buf = StringBuilder()
        var kind = Block.Kind.Paragraph
        var quoteDepth = 0
        // Ordered list counters, innermost last; null marks a bullet list.
        val lists = ArrayDeque<IntArray?>()
        var number = 0
        fun flush() {
            val text = buf.toString().trim()
            buf.clear()
            val plain = plainText(text).replace('\u00A0', ' ').trim()
            if (plain.isNotEmpty()) {
                val k = if (quoteDepth > 0 && kind == Block.Kind.Paragraph) Block.Kind.Quote else kind
                // Trailing breaks would leave empty lines inside the block.
                out += Block(k, text.replace(Regex("(\\s*<br\\s*/?>\\s*)+$", RegexOption.IGNORE_CASE), ""), number)
            }
            kind = Block.Kind.Paragraph
            number = 0
        }
        var pos = 0
        for (m in blockTag.findAll(html)) {
            buf.append(html, pos, m.range.first)
            pos = m.range.last + 1
            val closing = m.groupValues[1] == "/"
            when (val tag = m.groupValues[2].lowercase()) {
                "br" -> {
                    // Two breaks in a row end a paragraph; one stays a line break.
                    val t = buf.trimEnd()
                    if (t.endsWith("<br>")) { buf.setLength(t.length - 4); flush() } else buf.append("<br>")
                }
                "hr" -> { flush(); out += Block(Block.Kind.Rule, "") }
                "blockquote" -> { flush(); quoteDepth = (quoteDepth + if (closing) -1 else 1).coerceAtLeast(0) }
                "ul", "ol" -> {
                    flush()
                    if (closing) lists.removeLastOrNull() else lists.addLast(if (tag == "ol") intArrayOf(0) else null)
                }
                "li" -> {
                    flush()
                    if (!closing) {
                        val counter = lists.lastOrNull()
                        if (counter != null) { counter[0]++; kind = Block.Kind.Numbered; number = counter[0] } else kind = Block.Kind.Bullet
                    }
                }
                else -> {
                    flush()
                    if (!closing && tag.length == 2 && tag[0] == 'h') kind = Block.Kind.Heading
                }
            }
        }
        buf.append(html, pos, html.length)
        flush()
        return out
    }

    /** Plain text of [html], for previews and reading time. */
    fun plainText(html: String): String =
        html.replace(Regex("<[^>]+>"), " ").replace("&nbsp;", " ").replace("&amp;", "&")
            .replace(Regex("\\s+"), " ").trim()

    fun readingMinutes(html: String): Int {
        val words = plainText(html).split(' ').count { it.isNotEmpty() }
        return if (words == 0) 0 else maxOf(1, Math.round(words / 220f))
    }
}
