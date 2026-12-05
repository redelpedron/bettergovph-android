package io.github.redelpedron.bettergovlite.data

import android.content.Context
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject

/**
 * The government directory from bettergov.ph/government, bundled in the APK
 * so it works offline. The files under assets/bettergov/directory are
 * BetterGov.ph's src/data/directory files, copied unchanged (CC BY-NC-ND 4.0)
 * at [Hotlines.SNAPSHOT].
 *
 * Every file has its own shape, so records become a generic tree of
 * [DirItem]s: a title, plain fields, and named groups of child items.
 */
object OfflineDirectory {
    const val DIR = "bettergov/directory"

    data class Section(val id: String, val label: String, val records: List<Record>)

    data class Record(
        val id: String,
        val title: String,
        val subtitle: String?,
        val item: DirItem,
        /** Lowercased title, subtitle and every nested name, for search. */
        val searchText: String,
    )

    private val json = Json { ignoreUnknownKeys = true }

    /** Reads the bundled files with [read] (a path under [DIR] to its text). */
    fun load(read: (String) -> String, lguFiles: List<String>): List<Section> {
        fun list(file: String) = json.parseToJsonElement(read(file)).jsonArray.mapNotNull { it as? JsonObject }
        fun section(id: String, label: String, objs: List<JsonObject>, subtitle: (JsonObject) -> String? = { null }) =
            Section(id, label, objs.mapIndexedNotNull { i, o -> record("$id-$i", o, subtitle(o)) })

        val diplomatic = json.parseToJsonElement(read("diplomatic.json")).jsonObject
        val lgus = lguFiles.sorted().mapNotNull { json.parseToJsonElement(read("lgu/$it")) as? JsonObject }

        return listOf(
            section("executive", "Executive", list("executive.json")),
            section("departments", "Departments", list("departments.json")),
            section("congress", "Senate and House", list("legislative.json")),
            section("house", "House members", list("house_members.json")) { o ->
                listOfNotNull(o.str("district"), o.str("province_city")).joinToString(" · ")
            },
            section("partylist", "Party-list representatives", list("party_list_representatives.json")) { it.str("party_list") },
            section("courts", "Courts", list("judicial.json")) { it.str("office_type") },
            section("constitutional", "Constitutional bodies and agencies", list("constitutional.json")) { it.str("office_type") },
            Section(
                "diplomatic",
                "Embassies, consulates and organizations",
                diplomatic.entries.flatMap { (group, items) ->
                    (items as? JsonArray).orEmpty().mapIndexedNotNull { i, o ->
                        (o as? JsonObject)?.let { record("dip-$group-$i", it, listOfNotNull(group, it.str("office_name")).joinToString(" · ")) }
                    }
                },
            ),
            section("lgu", "Local governments", lgus),
        )
    }

    fun loadAssets(context: Context): List<Section> {
        val assets = context.assets
        return load(
            read = { path -> assets.open("$DIR/$path").bufferedReader().use { it.readText() } },
            lguFiles = assets.list("$DIR/lgu").orEmpty().filter { it.endsWith(".json") },
        )
    }

    private fun record(id: String, obj: JsonObject, subtitle: String?): Record? {
        val item = toItem(obj, "")
        val title = item.title ?: return null
        val names = buildList { collectNames(item, this) }
        return Record(
            id = id,
            title = title,
            subtitle = subtitle?.ifBlank { null },
            item = item,
            searchText = (listOf(title, subtitle.orEmpty()) + names).joinToString("\n").lowercase(),
        )
    }

    private fun collectNames(item: DirItem, out: MutableList<String>) {
        item.title?.let(out::add)
        item.groups.forEach { g -> g.items.forEach { collectNames(it, out) } }
    }

    // Keys that name a record, in order of preference.
    private val titleKeys = listOf(
        "name", "office_name", "organization_name", "office", "chamber", "country", "city", "municipality",
        "province", "region", "office_division",
    )
    private val hiddenKeys = setOf("slug", "officials_source", "id")

    /** [titleKey] overrides which field names the item (e.g. "title" for visa policies). */
    fun toItem(obj: JsonObject, parentKey: String = "", titleKey: String? = null): DirItem {
        val titleKey = titleKey ?: titleKeys.firstOrNull { obj.str(it) != null }
        val fields = mutableListOf<DirField>()
        val groups = mutableListOf<DirGroup>()
        for ((key, value) in obj) {
            if (key == titleKey || key in hiddenKeys) continue
            when (value) {
                is JsonPrimitive -> value.contentOrNull()?.let { fields += DirField.of(key, it) }
                is JsonObject -> groups += DirGroup(humanize(key), listOf(toItem(value, key)))
                is JsonArray -> {
                    val objects = value.filterIsInstance<JsonObject>()
                    if (objects.isNotEmpty()) {
                        groups += DirGroup(humanize(key), objects.map { toItem(it, key) })
                    } else {
                        val texts = value.mapNotNull { (it as? JsonPrimitive)?.contentOrNull() }
                        if (texts.isNotEmpty()) {
                            val field = DirField.of(key, texts.joinToString("; "))
                            // Phone lists stay one dialable field; other lists become bullets.
                            fields += if (field.kind == DirField.Kind.Phone) field else field.copy(
                                value = texts.joinToString("\n"),
                                kind = DirField.Kind.Bullets,
                            )
                        }
                    }
                }
            }
        }
        // A lone person under a role key ("secretary": {...}) keeps the key as its role.
        if (titleKey == "name" && fields.none { it.kind == DirField.Kind.Role } && parentKey.isNotEmpty() &&
            !parentKey.endsWith("s")
        ) {
            fields.add(0, DirField("Role", humanize(parentKey), DirField.Kind.Role))
        }
        return DirItem(titleKey?.let { obj.str(it) }, fields, groups)
    }

    // "office_name" and "minimumRequirements" both read as plain words.
    internal fun humanize(key: String): String =
        key.replace(Regex("([a-z])([A-Z])")) { "${it.groupValues[1]} ${it.groupValues[2].lowercase()}" }
            .replace('_', ' ').trim().replaceFirstChar { it.uppercase() }

    private fun JsonPrimitive.contentOrNull(): String? = content.trim().takeIf { it.isNotEmpty() && it != "null" }

    private fun JsonObject.str(key: String): String? = (this[key] as? JsonPrimitive)?.contentOrNull()

}

data class DirItem(val title: String?, val fields: List<DirField>, val groups: List<DirGroup>)

data class DirGroup(val label: String, val items: List<DirItem>)

data class DirField(val label: String, val value: String, val kind: Kind) {
    enum class Kind { Text, Role, Phone, Email, Web, Bullets }

    /** Parts of a phone field that can be dialed: skips fax ("F") and extension-only parts. */
    val dialable: List<Pair<String, String>>
        get() = if (kind != Kind.Phone) {
            emptyList()
        } else {
            value.split(';', ',').map { it.trim() }.filter { it.isNotEmpty() }.mapNotNull { part ->
                if (Regex("\\s(T?F|fax)$", RegexOption.IGNORE_CASE).containsMatchIn(part)) return@mapNotNull null
                if (part.startsWith("loc", ignoreCase = true)) return@mapNotNull null
                val digits = Hotlines.dialable(part.removePrefix("(632) ").let { if (it != part) "(02) $it" else it })
                if (digits.length >= 7) part to digits else null
            }
        }

    companion object {
        private val phoneKeys = setOf("trunkline", "trunklines", "contact", "phone", "telephone", "mobile", "hotline")

        fun of(key: String, value: String): DirField {
            val k = key.lowercase()
            val kind = when {
                k == "role" || k == "title" -> Kind.Role
                k in phoneKeys -> Kind.Phone
                k.contains("email") -> Kind.Email
                k == "website" || k == "url" -> Kind.Web
                else -> Kind.Text
            }
            return DirField(OfflineDirectory.humanize(key), value, kind)
        }
    }
}
