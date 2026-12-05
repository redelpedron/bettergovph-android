package io.github.redelpedron.bettergovlite.data

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull

/**
 * Flood-control records come straight from BetterGov.ph's data files, whose
 * fields vary. This mapper reads what is there and skips what isn't.
 */
object RecordMappers {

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

    private fun JsonObject.text(key: String): String? {
        val element = this[key] as? JsonPrimitive ?: return null
        if (!element.isString) return null
        return element.content.trim().ifEmpty { null }
    }
}
