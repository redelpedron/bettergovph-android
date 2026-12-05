package io.github.redelpedron.bettergovlite.data

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**
 * bettergov.ph/philippines (about, history, regions, culture), offline.
 * about-philippines.json is the site's English text file, copied unchanged;
 * philippines.json holds the regions, culture lists and source links exported
 * unchanged from the site's page code (see NOTICE.md), both at [Hotlines.SNAPSHOT].
 */
object Philippines {
    const val DIR = "bettergov/philippines"

    @Serializable data class Hero(val eyebrow: String? = null, val title: String, val description: String)
    @Serializable data class Fact(val num: String, val sub: String, val desc: String)
    @Serializable data class Factbox(val items: Map<String, Fact>)
    @Serializable data class Paragraphs(val title: String, val meta: String? = null, val paragraphs: List<String>)
    @Serializable data class NationalSymbol(val label: String, val title: String, val desc: String)
    @Serializable data class Symbols(val title: String, val meta: String? = null, val items: Map<String, NationalSymbol>)
    @Serializable data class LabelValue(val label: String, val value: String)
    @Serializable data class KeyInfo(val title: String, val items: Map<String, LabelValue>)

    @Serializable
    data class About(
        val hero: Hero,
        val factbox: Factbox,
        val overview: Paragraphs,
        val symbols: Symbols,
        val keyInformation: KeyInfo,
    )

    @Serializable data class Era(val id: String, val yr: String, val title: String, val blurb: String)
    @Serializable
    data class Entry(
        val id: String,
        val chapter: String,
        val yr: String,
        val title: String,
        val body: String,
        val sources: List<String> = emptyList(),
    )
    @Serializable data class TitleBody(val title: String, val body: String)
    @Serializable data class Intro(val eyebrow: String? = null, val title: String, val body: String)
    @Serializable
    data class Milestones(val eyebrow: String? = null, val title: String, val declaration: String, val recognition: String)

    @Serializable
    data class History(
        val hero: Hero,
        val intro: Intro,
        val eras: List<Era>,
        val entries: List<Entry>,
        val scholarNote: TitleBody,
        val milestones: Milestones,
        val sourcesTitle: String,
        val sourcesDescription: String,
    )

    @Serializable data class RegionSections(val regionalOverview: Paragraphs)
    @Serializable data class NameLanguages(val name: String, val languages: String)
    @Serializable data class RegionalLanguages(val title: String, val regions: Map<String, NameLanguages>)
    @Serializable data class Sidebar(val quickFacts: JsonObject, val regionalLanguages: RegionalLanguages)
    @Serializable data class Regions(val sections: RegionSections, val sidebar: Sidebar)

    @Serializable private data class AboutFile(val about: About, val history: History, val regions: Regions)

    @Serializable
    data class Region(
        val code: String,
        val name: String,
        val cap: String,
        val pop: String,
        val prov: String,
        val note: String,
        val slug: String? = null,
    )
    @Serializable data class Festival(val name: String, val month: String, val place: String, val body: String)
    @Serializable data class Source(val title: String, val url: String)
    @Serializable
    data class Culture(
        val languages: List<List<String>>,
        val festivals: List<Festival>,
        val foods: List<List<String>>,
        val sources: Map<String, Source>,
    )
    @Serializable
    private data class ExportFile(
        val regions: Map<String, List<Region>>,
        val culture: Culture,
        val historySources: Map<String, Source>,
    )

    data class Data(
        val about: About,
        val history: History,
        val regions: Regions,
        /** Island group ("Luzon", "Visayas", "Mindanao") to its regions, in the site's order. */
        val regionGroups: Map<String, List<Region>>,
        val culture: Culture,
        val historySources: Map<String, Source>,
    ) {
        /** The quick facts as label and value, skipping the box title. */
        val quickFacts: List<LabelValue>
            get() = regions.sidebar.quickFacts.values.mapNotNull { it.labelValue() }

        val quickFactsTitle: String?
            get() = (regions.sidebar.quickFacts["title"] as? JsonPrimitive)?.content

        fun entries(era: Era): List<Entry> = history.entries.filter { it.chapter == era.id }
    }

    private val json = Json { ignoreUnknownKeys = true }

    fun parse(aboutText: String, exportText: String): Data {
        val a = json.decodeFromString<AboutFile>(aboutText)
        val e = json.decodeFromString<ExportFile>(exportText)
        return Data(a.about, a.history, a.regions, e.regions, e.culture, e.historySources)
    }

    fun load(context: Context): Data {
        fun read(name: String) = context.assets.open("$DIR/$name").bufferedReader().use { it.readText() }
        return parse(read("about-philippines.json"), read("philippines.json"))
    }

    private fun JsonElement.labelValue(): LabelValue? {
        val o = this as? JsonObject ?: return null
        val label = (o["label"] as? JsonPrimitive)?.content ?: return null
        val value = (o["value"] as? JsonPrimitive)?.content ?: return null
        return LabelValue(label, value)
    }
}
