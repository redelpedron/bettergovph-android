package io.github.redelpedron.bettergovlite.data

/**
 * The small Markdown subset BetterGov.ph's guides use: headings, paragraphs,
 * blockquotes, bullet, checkbox and numbered lists, GFM tables, bold and
 * links. Parsed to plain blocks so the UI renders them natively.
 */
object Markdown {

    sealed interface Block {
        data class Heading(val level: Int, val text: List<Span>) : Block
        data class Paragraph(val text: List<Span>) : Block
        data class Quote(val paragraphs: List<List<Span>>) : Block
        data class ListItem(val marker: Marker, val number: Int, val text: List<Span>) : Block
        data class Table(val header: List<List<Span>>, val rows: List<List<List<Span>>>) : Block
    }

    enum class Marker { Bullet, Check, Number }

    data class Span(val text: String, val bold: Boolean = false, val url: String? = null)

    private val numbered = Regex("^(\\d+)\\.\\s+(.*)")

    fun parse(source: String): List<Block> {
        val blocks = mutableListOf<Block>()
        val lines = source.replace("\r\n", "\n").lines()
        var i = 0
        while (i < lines.size) {
            val line = lines[i]
            val trimmed = line.trim()
            when {
                trimmed.isEmpty() -> i++
                trimmed.startsWith("#") -> {
                    val level = trimmed.takeWhile { it == '#' }.length
                    blocks += Block.Heading(level, inline(trimmed.drop(level).trim()))
                    i++
                }
                trimmed.startsWith(">") -> {
                    val paras = mutableListOf<List<Span>>()
                    val buf = StringBuilder()
                    while (i < lines.size && lines[i].trim().startsWith(">")) {
                        val body = lines[i].trim().removePrefix(">").trim()
                        if (body.isEmpty()) {
                            if (buf.isNotEmpty()) paras += inline(buf.toString()).also { buf.clear() }
                        } else {
                            if (buf.isNotEmpty()) buf.append(' ')
                            buf.append(body)
                        }
                        i++
                    }
                    if (buf.isNotEmpty()) paras += inline(buf.toString())
                    blocks += Block.Quote(paras)
                }
                trimmed.startsWith("|") -> {
                    val rows = mutableListOf<List<String>>()
                    while (i < lines.size && lines[i].trim().startsWith("|")) {
                        rows += cells(lines[i].trim())
                        i++
                    }
                    val data = rows.filterNot { r -> r.all { c -> c.matches(Regex(":?-{3,}:?")) } }
                    if (data.isNotEmpty()) {
                        blocks += Block.Table(data.first().map(::inline), data.drop(1).map { r -> r.map(::inline) })
                    }
                }
                trimmed.startsWith("- [ ] ") || trimmed.startsWith("- [x] ") -> {
                    blocks += Block.ListItem(Marker.Check, 0, inline(trimmed.drop(6)))
                    i++
                }
                trimmed.startsWith("- ") || trimmed.startsWith("* ") -> {
                    blocks += Block.ListItem(Marker.Bullet, 0, inline(trimmed.drop(2)))
                    i++
                }
                numbered.matches(trimmed) -> {
                    val m = numbered.find(trimmed)!!
                    blocks += Block.ListItem(Marker.Number, m.groupValues[1].toInt(), inline(m.groupValues[2]))
                    i++
                }
                else -> {
                    blocks += Block.Paragraph(inline(trimmed))
                    i++
                }
            }
        }
        return blocks
    }

    private fun cells(row: String): List<String> =
        row.trim().removePrefix("|").removeSuffix("|").split(Regex("(?<!\\\\)\\|")).map { it.trim() }

    // **bold**, [text](url) and backslash escapes; links may sit inside bold.
    private val token = Regex("\\*\\*(.+?)\\*\\*|\\[((?:\\\\.|[^\\]])+)]\\(([^)\\s]+)\\)")

    fun inline(text: String, bold: Boolean = false): List<Span> {
        val out = mutableListOf<Span>()
        var pos = 0
        for (m in token.findAll(text)) {
            if (m.range.first > pos) out += Span(unescape(text.substring(pos, m.range.first)), bold)
            if (m.groups[1] != null) {
                out += inline(m.groupValues[1], bold = true)
            } else {
                out += Span(unescape(m.groupValues[2]), bold, m.groupValues[3])
            }
            pos = m.range.last + 1
        }
        if (pos < text.length) out += Span(unescape(text.substring(pos)), bold)
        return out.filter { it.text.isNotEmpty() }
    }

    private fun unescape(s: String) = s.replace(Regex("\\\\([\\\\`*_\\[\\]()#+\\-.!|])"), "$1")
}
