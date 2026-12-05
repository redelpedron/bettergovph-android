package io.github.redelpedron.bettergovlite.data

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull

/**
 * Directory and flood-control records come straight from BetterGov.ph's
 * data files, whose fields differ between offices, officials and projects.
 * These mappers read what is there and skip what isn't.
 */
object RecordMappers {

    fun directory(hit: JsonObject): DirectoryEntry? {
        val base = SearchHitMapper.map(hit) ?: return null
        val contact = hit["contact"] as? JsonObject
        val phones = listOfNotNull(
            hit["trunkline"], hit["trunklines"], hit["phone"], contact?.get("phone"),
        ).flatMap { strings(it) }.distinct()
        val kind = hit.text("office_type")
            ?: hit.text("district")?.let { "District representative · $it" }
            ?: hit.text("party_list")?.let { "Party-list representative · $it" }
            ?: hit.text("province_city")
        return DirectoryEntry(
            id = base.id,
            title = base.title,
            kind = kind,
            description = hit.text("description"),
            address = hit.text("address") ?: contact?.text("address"),
            phones = phones,
            email = hit.text("email") ?: contact?.text("email"),
            website = hit.text("website")?.let { if (it.startsWith("http")) it else "https://$it" },
            pageUrl = base.url,
        )
    }

    fun floodProject(hit: JsonObject): FloodProject? {
        val description = hit.text("ProjectDescription") ?: hit.text("project_title") ?: return null
        val location = listOfNotNull(hit.text("Municipality"), hit.text("Province"), hit.text("Region"))
            .distinct().joinToString(", ").ifEmpty { hit.text("location") }
        return FloodProject(
            id = hit.text("GlobalID") ?: hit.text("objectID") ?: hit.text("slug") ?: description,
            description = description,
            location = location,
            contractor = hit.text("Contractor") ?: hit.text("contractor"),
            cost = (hit["ContractCost"] as? JsonPrimitive)?.let { it.doubleOrNull ?: it.content.toDoubleOrNull() }
                ?: (hit["contract_cost_numeric"] as? JsonPrimitive)?.doubleOrNull,
            year = hit.text("InfraYear") ?: (hit["InfraYear"] as? JsonPrimitive)?.content,
            typeOfWork = hit.text("TypeofWork"),
        )
    }

    /** A phone field may be one string, a list of strings or a list of objects. */
    private fun strings(element: JsonElement): List<String> = when (element) {
        is JsonPrimitive -> if (element.isString) {
            element.content.split(';', '/', '\n').map { it.trim() }.filter { it.isNotEmpty() }
        } else {
            emptyList()
        }
        is JsonArray -> element.flatMap { item ->
            when (item) {
                is JsonObject -> listOfNotNull(item.text("number") ?: item.text("phone") ?: item.text("trunkline"))
                else -> strings(item)
            }
        }
        is JsonObject -> listOfNotNull(element.text("number") ?: element.text("phone"))
    }

    private fun JsonObject.text(key: String): String? {
        val element = this[key] as? JsonPrimitive ?: return null
        if (!element.isString) return null
        return element.content.trim().ifEmpty { null }
    }
}
