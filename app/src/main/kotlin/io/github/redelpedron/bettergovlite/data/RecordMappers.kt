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
        val description = hit.string("ProjectDescription") ?: hit.string("project_title") ?: return null
        val location = listOfNotNull(hit.string("Municipality"), hit.string("Province"), hit.string("Region"))
            .distinct().joinToString(", ").ifEmpty { hit.string("location") }
        return FloodProject(
            id = hit.string("GlobalID") ?: hit.string("objectID") ?: hit.string("slug") ?: description,
            description = description,
            location = location,
            contractor = hit.string("Contractor") ?: hit.string("contractor"),
            cost = (hit["ContractCost"] as? JsonPrimitive)?.let { it.doubleOrNull ?: it.content.toDoubleOrNull() }
                ?: (hit["contract_cost_numeric"] as? JsonPrimitive)?.doubleOrNull,
            year = hit.string("InfraYear") ?: (hit["InfraYear"] as? JsonPrimitive)?.content,
            typeOfWork = hit.string("TypeofWork"),
        )
    }

}
