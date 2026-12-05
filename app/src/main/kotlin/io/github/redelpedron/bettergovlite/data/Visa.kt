package io.github.redelpedron.bettergovlite.data

import android.content.Context
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject

/**
 * bettergov.ph/travel/visa and /travel/visa-types, offline. The files under
 * assets/bettergov/visa are BetterGov.ph's src/data/visa JSON files, copied
 * unchanged (CC BY-NC-ND 4.0) at [Hotlines.SNAPSHOT].
 */
object Visa {
    const val DIR = "bettergov/visa"

    enum class Status { VisaFree, Special, VisaRequired }

    data class Country(val name: String, val status: Status, val duration: String?, val policy: DirItem?)

    data class Category(val name: String, val description: String?, val types: List<DirItem>)

    data class Data(
        val countries: List<Country>,
        /** Every entry policy, including ones not tied to a single country (Hong Kong, Macau, MECO ETA). */
        val policies: List<DirItem>,
        val requiredNote: String,
        val requiredUrl: String?,
        val policySource: String?,
        val policyUpdated: String?,
        val disclaimer: String?,
        val categories: List<Category>,
        val typesSource: String?,
        val typesUpdated: String?,
    )

    /**
     * Nationals the site lists as visa-required (bettergov.ph
     * src/pages/travel/visa/index.tsx, MIT); the policy file only describes them.
     */
    private val visaRequired = listOf(
        "Afghanistan", "Albania", "Algeria", "Armenia", "Azerbaijan", "Bangladesh", "Belarus",
        "Bosnia and Herzegovina", "Cuba", "Egypt", "Georgia", "Iran", "Iraq", "Jordan", "Lebanon", "Libya",
        "Moldova", "Montenegro", "Nigeria", "North Korea", "Pakistan", "Palestine", "Serbia", "Somalia",
        "South Sudan", "Sudan", "Syria", "Ukraine", "Yemen",
    )

    private val json = Json { ignoreUnknownKeys = true }

    fun load(context: Context): Data {
        fun read(name: String) = context.assets.open("$DIR/$name").bufferedReader().use { it.readText() }
        return parse(read("philippines_visa_policy.json"), read("philippines_visa_types.json"))
    }

    fun parse(policyText: String, typesText: String): Data {
        val policy = json.parseToJsonElement(policyText).jsonObject
        val types = json.parseToJsonElement(typesText).jsonObject
        val entries = policy["visaFreeEntryPolicies"]?.jsonArray.orEmpty().filterIsInstance<JsonObject>()
        val byId = entries.associateBy { it.str("id") }
        fun item(id: String) = byId[id]?.let { OfflineDirectory.toItem(it, titleKey = "title") }

        // Same mapping as the site: the 30 and 59 day lists, then India and China.
        val countries = linkedMapOf<String, Country>()
        for ((id, days) in listOf("thirty-days" to "30 days", "fifty-nine-days" to "59 days")) {
            val countryList = byId[id]?.get("countries") as? JsonArray ?: continue
            val pol = item(id)?.let { it.copy(fields = it.fields.filter { f -> f.label != "Countries" }) }
            countryList.mapNotNull { (it as? JsonPrimitive)?.content }.forEach {
                countries[it] = Country(it, Status.VisaFree, days, pol)
            }
        }
        countries["India"] = Country("India", Status.Special, "14 days (extendable to 21 days)", item("indian-nationals"))
        countries["China"] = Country("China", Status.Special, "7 days (extendable to 21 days)", item("chinese-nationals"))
        visaRequired.forEach { countries.putIfAbsent(it, Country(it, Status.VisaRequired, null, null)) }

        val required = policy["visaRequiredNationals"] as? JsonObject
        val source = policy["sourceInfo"] as? JsonObject
        val typesSource = types["sourceInfo"] as? JsonObject
        return Data(
            countries = countries.values.sortedBy { it.name },
            policies = entries.map { o ->
                // The country lists are shown in the checker; keep only the policy text here.
                OfflineDirectory.toItem(JsonObject(o - "countries"), titleKey = "title")
            },
            requiredNote = required?.str("description").orEmpty(),
            requiredUrl = required?.str("url"),
            policySource = source?.str("officialSource"),
            policyUpdated = source?.str("lastUpdated"),
            disclaimer = source?.str("disclaimer"),
            categories = types["categories"]?.jsonArray.orEmpty().filterIsInstance<JsonObject>().map { c ->
                Category(
                    name = c.str("name") ?: c.str("id").orEmpty(),
                    description = c.str("description"),
                    types = (c["visaTypes"] as? JsonArray).orEmpty().filterIsInstance<JsonObject>()
                        .map { OfflineDirectory.toItem(it) },
                )
            },
            typesSource = typesSource?.str("source"),
            typesUpdated = typesSource?.str("lastUpdated"),
        )
    }

    /** Countries whose name contains [query], ignoring case. */
    fun filter(countries: List<Country>, query: String): List<Country> {
        val q = query.trim()
        return if (q.isEmpty()) countries else countries.filter { it.name.contains(q, ignoreCase = true) }
    }

    private fun JsonObject.str(key: String): String? =
        (this[key] as? JsonPrimitive)?.content?.trim()?.takeIf { it.isNotEmpty() && it != "null" }
}
