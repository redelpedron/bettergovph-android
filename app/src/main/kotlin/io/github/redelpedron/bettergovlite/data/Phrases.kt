package io.github.redelpedron.bettergovlite.data

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer

/**
 * bettergov.ph/travel/communicating: the travel phrasebook, exported
 * unchanged by tools/phrases2json.mjs into assets/bettergov/travel.
 */
object Phrases {
    const val ASSET = "bettergov/travel/phrases.json"

    @Serializable
    data class Phrase(
        val english: String,
        val chinese: String,
        val korean: String,
        val japanese: String,
        val tagalog: String,
        val visaya: String,
        val arabic: String,
    ) {
        fun foreign(lang: Lang): String? = when (lang) {
            Lang.English -> null
            Lang.Chinese -> chinese
            Lang.Korean -> korean
            Lang.Japanese -> japanese
            Lang.Arabic -> arabic
        }
    }

    @Serializable data class Category(val category: String, val phrases: List<Phrase>)

    /** The site's "Foreign language" choices, with its labels. */
    enum class Lang(val label: String) {
        English("English"),
        Chinese("中文 Chinese"),
        Korean("한국어 Korean"),
        Japanese("日本語 Japanese"),
        Arabic("العربية Arabic"),
    }

    fun parse(text: String): List<Category> = lenientJson.decodeFromString(ListSerializer(Category.serializer()), text)

    fun load(context: Context): List<Category> = parse(context.assets.open(ASSET).bufferedReader().use { it.readText() })
}
