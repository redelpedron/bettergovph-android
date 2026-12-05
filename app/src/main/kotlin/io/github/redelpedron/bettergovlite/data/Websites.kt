package io.github.redelpedron.bettergovlite.data

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive

/**
 * bettergov.ph/services/websites: official websites of agencies, bureaus,
 * SUCs and posts, from the site's src/data/websites.json copied unchanged
 * into assets/bettergov/government.
 */
object Websites {
    const val ASSET = "bettergov/government/websites.json"

    @Serializable
    data class Raw(
        val name: String,
        val slug: String,
        val email: JsonElement? = null,
        val website: String? = null,
        val address: String? = null,
        val contact: String? = null,
        val type: String,
        @kotlinx.serialization.SerialName("parent_department") val parentDepartment: String? = null,
    )

    data class Site(
        val name: String,
        val slug: String,
        val url: String?,
        val emails: List<String>,
        val address: String?,
        val contact: String?,
        val type: String,
        val parent: String?,
    ) {
        val searchText: String = listOfNotNull(name, url, parent).joinToString(" ").lowercase()
    }

    /** The site's labels for each type (TYPE_LABELS in src/pages/services/websites). */
    private val TYPE_LABELS = mapOf(
        "departments" to "Department",
        "executive" to "Executive Office",
        "legislative" to "Legislative",
        "constitutional" to "Constitutional / SUC",
        "bureau" to "Bureau",
        "attached-agencies" to "Attached Agency",
        "diplomatic" to "Diplomatic",
        "foreign-service" to "Foreign Service",
        "regional-office" to "Regional Office",
        "under-administrative_supervision" to "Admin. Supervision",
        "under-supervision_and_control" to "Supervision & Control",
    )

    fun typeLabel(t: String): String = TYPE_LABELS[t] ?: t.replace('-', ' ')

    /** The site's own link rule: add https:// when the address has no scheme. */
    fun url(website: String?): String? = website?.trim()?.takeIf { it.isNotEmpty() }?.let { if (it.startsWith("http")) it else "https://$it" }

    private fun emails(e: JsonElement?): List<String> = when (e) {
        null -> emptyList()
        is JsonPrimitive -> listOfNotNull(e.content.takeIf { e.isString && it.isNotBlank() })
        else -> runCatching { e.jsonArray.map { it.jsonPrimitive.content } }.getOrDefault(emptyList())
    }

    fun parse(text: String): List<Site> =
        lenientJson.decodeFromString(ListSerializer(Raw.serializer()), text).map {
            Site(it.name, it.slug, url(it.website), emails(it.email), it.address, it.contact, it.type, it.parentDepartment)
        }

    fun load(context: Context): List<Site> = parse(context.assets.open(ASSET).bufferedReader().use { it.readText() })
}
