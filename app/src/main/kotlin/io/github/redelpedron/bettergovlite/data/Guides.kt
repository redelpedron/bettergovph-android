package io.github.redelpedron.bettergovlite.data

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Step-by-step guides from bettergov.ph/guides, bundled for offline reading.
 * assets/bettergov/guides holds BetterGov.ph's src/data/guides manifest and
 * articles, copied unchanged at [Hotlines.SNAPSHOT].
 */
object Guides {
    const val DIR = "bettergov/guides"

    private val json = Json { ignoreUnknownKeys = true }

    fun parseManifest(text: String): List<Guide> = json.decodeFromString(text)

    fun manifest(context: Context): List<Guide> =
        parseManifest(context.assets.open("$DIR/manifest.json").bufferedReader().use { it.readText() })

    fun article(context: Context, id: String): List<Markdown.Block> =
        Markdown.parse(context.assets.open("$DIR/$id.md").bufferedReader().use { it.readText() })
}

@Serializable
data class Guide(
    val id: String,
    val title: String,
    val agency: String = "",
    val cat: String = "",
    val lede: String = "",
    val steps: Int = 0,
    val time: String = "",
    val reviewedAt: String = "",
)
