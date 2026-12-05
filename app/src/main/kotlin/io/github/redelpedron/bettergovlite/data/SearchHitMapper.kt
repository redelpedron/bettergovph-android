package io.github.redelpedron.bettergovlite.data

import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import java.net.URLEncoder

/**
 * Turns a raw hit from the `bettergov` search index into a [SearchResult].
 *
 * The index mixes services, offices, officials, websites and pages, each with
 * its own fields. Title and link rules are ported from the site's
 * src/pages/Search.tsx and src/lib/searchResults.ts (MIT) so a hit opens the
 * same page it would on bettergov.ph.
 */
object SearchHitMapper {
    const val SITE = "https://bettergov.ph"

    private val typeLabels = mapOf(
        "website" to "Website",
        "directory_item" to "Directory",
        "service" to "Service",
        "guide" to "Guide",
        "page" to "Page",
    )

    fun map(hit: JsonObject): SearchResult? {
        val title = hit.text("service") ?: hit.text("name") ?: hit.text("office_name")
            ?: hit.text("office") ?: hit.text("title") ?: return null
        val category = (hit["category"] as? JsonObject)?.text("name")
            ?: hit.text("category") ?: hit.text("section")
        return SearchResult(
            id = hit.text("objectID") ?: hit.text("id") ?: title,
            title = title,
            description = hit.text("description"),
            typeLabel = hit.text("type")?.let { typeLabels[it] ?: humanize(it) },
            category = category,
            url = link(hit),
        )
    }

    fun link(hit: JsonObject): String {
        val url = hit.text("url")
        if (url != null) return if (url.startsWith("/")) SITE + url else url

        val website = hit.text("website")
        if (hit.text("type") == "website" && website != null) {
            return if (Regex("^https?://", RegexOption.IGNORE_CASE).containsMatchIn(website)) {
                website
            } else {
                "https://$website"
            }
        }

        val path = hit.text("siteUrl")
            ?: (if (hit.text("type") == "directory_item") directoryPage(hit) else null)
            ?: "/government"
        return if (path.startsWith("/")) SITE + path else path
    }

    private fun directoryPage(hit: JsonObject): String? {
        val name = hit.text("name")
        if (hit.containsKey("district") && name != null) {
            return "/government/legislative/house-members?q=${encode(surname(name))}"
        }
        if (hit.containsKey("party_list") && name != null) {
            return "/government/legislative/party-list-members?q=${encode(surname(name))}"
        }
        val slug = hit.text("slug")
        if (hit.containsKey("chamber") && slug != null) return "/government/legislative/$slug"
        val officeType = hit.text("office_type").orEmpty()
        if ("GOCC" in officeType) return "/government/constitutional/goccs"
        if ("SUC" in officeType) return "/government/constitutional/sucs"
        if (slug == "diplomatic") return "/government/diplomatic"
        return null
    }

    /** "ABANTE, BIENVENIDO M., JR." becomes "Abante". */
    internal fun surname(name: String): String =
        name.substringBefore(',').trim().lowercase()
            .replace(Regex("(^|[\\s-])\\p{L}")) { it.value.uppercase() }

    private fun humanize(value: String) =
        value.replace(Regex("[_-]+"), " ").replaceFirstChar { it.uppercase() }

    // String charset overload: the Charset one needs API 33.
    // encode() uses '+' for spaces; the site's encodeURIComponent uses %20.
    private fun encode(value: String) = URLEncoder.encode(value, "UTF-8").replace("+", "%20")

    private fun JsonObject.text(key: String): String? {
        val element: JsonElement = this[key] ?: return null
        if (element is JsonNull || element !is JsonPrimitive || !element.isString) return null
        return element.content.trim().ifEmpty { null }
    }
}
