package io.github.redelpedron.bettergovlite.data

import kotlinx.serialization.json.JsonObject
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
        val title = hit.string("service") ?: hit.string("name") ?: hit.string("office_name")
            ?: hit.string("office") ?: hit.string("title") ?: return null
        val category = (hit["category"] as? JsonObject)?.string("name")
            ?: hit.string("category") ?: hit.string("section")
        return SearchResult(
            id = hit.string("objectID") ?: hit.string("id") ?: title,
            title = title,
            description = hit.string("description"),
            typeLabel = hit.string("type")?.let { typeLabels[it] ?: humanize(it) },
            category = category,
            url = link(hit),
        )
    }

    fun link(hit: JsonObject): String {
        val url = hit.string("url")
        if (url != null) return if (url.startsWith("/")) SITE + url else url

        val website = hit.string("website")
        if (hit.string("type") == "website" && website != null) {
            return if (Regex("^https?://", RegexOption.IGNORE_CASE).containsMatchIn(website)) {
                website
            } else {
                "https://$website"
            }
        }

        val path = hit.string("siteUrl")
            ?: (if (hit.string("type") == "directory_item") directoryPage(hit) else null)
            ?: "/government"
        return if (path.startsWith("/")) SITE + path else path
    }

    private fun directoryPage(hit: JsonObject): String? {
        val name = hit.string("name")
        if (hit.containsKey("district") && name != null) {
            return "/government/legislative/house-members?q=${encode(surname(name))}"
        }
        if (hit.containsKey("party_list") && name != null) {
            return "/government/legislative/party-list-members?q=${encode(surname(name))}"
        }
        val slug = hit.string("slug")
        if (hit.containsKey("chamber") && slug != null) return "/government/legislative/$slug"
        val officeType = hit.string("office_type").orEmpty()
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

}
