package io.github.redelpedron.bettergovlite.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.Cache
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.text.Normalizer
import java.util.concurrent.TimeUnit

/**
 * Photos of officials from Wikimedia Commons, the source bettergov.ph itself
 * uses for its official portraits. bettergov.ph's directory has names but no
 * pictures, so the app looks a person up on Wikidata and takes the Commons
 * image (P18) only when exactly one Filipino human (P31 Q5, P27 Q928) has
 * both their given name and surname in a label or alias: an unsure match
 * shows initials rather than someone else's face. Every photo keeps its
 * author, license and file page for the credit.
 *
 * Lookups are kept on disk (a miss is retried after [RETRY_MISS_MS]), and
 * images go through an HTTP cache, so each person is fetched once.
 */
class CommonsPhotos(cacheDir: File) {
    @Serializable
    data class Photo(
        val thumbUrl: String,
        val fullUrl: String,
        val pageUrl: String,
        val artist: String? = null,
        val license: String? = null,
    )

    @Serializable
    private data class Entry(val photo: Photo? = null, val at: Long)

    private val dir = File(cacheDir, "portraits").apply { mkdirs() }
    private val indexFile = File(dir, "lookups.json")
    private val indexSerializer = MapSerializer(String.serializer(), Entry.serializer())
    private val mutex = Mutex()
    private var index: MutableMap<String, Entry>? = null

    // Wikimedia asks clients to go easy: a few requests at a time.
    private val gate = Semaphore(3)

    val client: OkHttpClient = OkHttpClient.Builder()
        .cache(Cache(File(dir, "http"), 25L * 1024 * 1024))
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .addInterceptor { chain ->
            chain.proceed(chain.request().newBuilder().header("User-Agent", BetterGovApi.USER_AGENT).build())
        }
        .build()

    /** The person's photo, or null when there is no sure match (or no network on first look). */
    suspend fun find(name: String): Photo? {
        val key = searchName(name) ?: return null
        val now = System.currentTimeMillis()
        loadIndex()[key]?.let { e -> if (e.photo != null || now - e.at < RETRY_MISS_MS) return e.photo }
        val photo = runCatching { gate.withPermit { withContext(Dispatchers.IO) { lookup(key) } } }
            .getOrElse { return null } // network trouble: not cached, try again next time
        mutex.withLock {
            loadIndexLocked()[key] = Entry(photo, now)
            runCatching { indexFile.writeText(lenientJson.encodeToString(indexSerializer, index!!)) }
        }
        return photo
    }

    private suspend fun loadIndex(): Map<String, Entry> = mutex.withLock { loadIndexLocked() }

    private fun loadIndexLocked(): MutableMap<String, Entry> = index ?: runCatching {
        lenientJson.decodeFromString(indexSerializer, indexFile.readText()).toMutableMap()
    }.getOrElse { mutableMapOf() }.also { index = it }

    private fun lookup(query: String): Photo? {
        val search = getJson(
            WIKIDATA.toHttpUrl().newBuilder()
                .addQueryParameter("action", "wbsearchentities").addQueryParameter("search", query)
                .addQueryParameter("language", "en").addQueryParameter("type", "item")
                .addQueryParameter("limit", "7").addQueryParameter("format", "json").build().toString(),
        )
        val ids = parseSearchIds(search)
        if (ids.isEmpty()) return null
        val entities = getJson(
            WIKIDATA.toHttpUrl().newBuilder()
                .addQueryParameter("action", "wbgetentities").addQueryParameter("ids", ids.joinToString("|"))
                .addQueryParameter("props", "claims|labels|aliases").addQueryParameter("languages", "en")
                .addQueryParameter("format", "json").build().toString(),
        )
        val file = pickImage(entities, query) ?: return null
        val info = getJson(
            COMMONS.toHttpUrl().newBuilder()
                .addQueryParameter("action", "query").addQueryParameter("titles", "File:$file")
                .addQueryParameter("prop", "imageinfo").addQueryParameter("iiprop", "url|extmetadata")
                .addQueryParameter("iiurlwidth", "480")
                .addQueryParameter("iiextmetadatafilter", "Artist|LicenseShortName")
                .addQueryParameter("format", "json").build().toString(),
        )
        return parseImageInfo(info)
    }

    private fun getJson(url: String): String =
        client.newCall(Request.Builder().url(url).build()).execute().use { r ->
            if (!r.isSuccessful) error("HTTP ${r.code}")
            r.body.string()
        }

    companion object {
        const val WIKIDATA = "https://www.wikidata.org/w/api.php"
        const val COMMONS = "https://commons.wikimedia.org/w/api.php"
        const val RETRY_MISS_MS = 30L * 24 * 60 * 60 * 1000

        private val honorifics = setOf(
            "H.E.", "HON.", "DR.", "ATTY.", "ENGR.", "SEC.", "USEC.", "ASEC.", "GEN.", "MR.", "MS.", "MRS.",
            "REV.", "FR.", "ARCH.", "CPA", "MD", "PHD", "LTGEN.", "MGEN.", "BGEN.", "COL.", "CAPT.", "AMB.",
        )
        private val suffixes = setOf("JR.", "JR", "SR.", "SR", "II", "III", "IV")

        /**
         * "ABANTE, BIENVENIDO M., JR." → "Bienvenido Abante"; "H.E. FERDINAND R. MARCOS JR." →
         * "Ferdinand Marcos": given names and surname, without titles, initials or suffixes.
         */
        fun searchName(name: String): String? {
            fun clean(words: List<String>) = words.map { it.trim() }.filter { w ->
                w.isNotEmpty() && w.uppercase() !in honorifics && w.uppercase() !in suffixes &&
                    !(w.trimEnd('.').length <= 1) && w.any(Char::isLetter)
            }
            val (given, surname) = if (',' in name) {
                val parts = name.split(',')
                clean(parts.getOrElse(1) { "" }.split(' ')) to clean(parts[0].split(' '))
            } else {
                val words = clean(name.split(' '))
                if (words.size < 2) return null
                words.dropLast(1) to listOf(words.last())
            }
            if (given.isEmpty() || surname.isEmpty()) return null
            return (given + surname).joinToString(" ") { w ->
                w.lowercase().split('-').joinToString("-") { it.replaceFirstChar(Char::titlecase) }
            }
        }

        private fun fold(s: String) = Normalizer.normalize(s, Normalizer.Form.NFD)
            .replace(Regex("\\p{M}+"), "").lowercase()

        fun parseSearchIds(text: String): List<String> =
            lenientJson.parseToJsonElement(text).jsonObject["search"]?.jsonArray
                ?.mapNotNull { it.jsonObject["id"]?.jsonPrimitive?.contentOrNull }.orEmpty()

        private fun JsonObject.claimIds(p: String): List<String> =
            this[p]?.jsonArray?.mapNotNull {
                it.jsonObject["mainsnak"]?.jsonObject?.get("datavalue")?.jsonObject?.get("value")?.let { v ->
                    runCatching { v.jsonObject["id"]?.jsonPrimitive?.contentOrNull }.getOrNull()
                        ?: runCatching { v.jsonPrimitive.contentOrNull }.getOrNull()
                }
            }.orEmpty()

        /**
         * The P18 file of the one Filipino human whose label or alias holds the
         * query's first given name and its surname; null when none or several do.
         */
        fun pickImage(entitiesJson: String, query: String): String? {
            val words = fold(query).split(' ').filter { it.isNotEmpty() }
            if (words.size < 2) return null
            val first = words.first()
            val last = words.last()
            val entities = lenientJson.parseToJsonElement(entitiesJson).jsonObject["entities"]?.jsonObject ?: return null
            val matches = entities.values.mapNotNull { e ->
                val o = e.jsonObject
                val claims = o["claims"]?.jsonObject ?: return@mapNotNull null
                if ("Q5" !in claims.claimIds("P31") || "Q928" !in claims.claimIds("P27")) return@mapNotNull null
                val image = claims.claimIds("P18").firstOrNull() ?: return@mapNotNull null
                val names = buildList {
                    o["labels"]?.jsonObject?.get("en")?.jsonObject?.get("value")?.jsonPrimitive?.contentOrNull?.let(::add)
                    o["aliases"]?.jsonObject?.get("en")?.jsonArray?.forEach { a ->
                        a.jsonObject["value"]?.jsonPrimitive?.contentOrNull?.let(::add)
                    }
                }.map { fold(it).split(' ', '-', '.').filter(String::isNotEmpty) }
                if (names.any { n -> first in n && last in n }) image else null
            }.distinct()
            return matches.singleOrNull()
        }

        fun parseImageInfo(text: String): Photo? {
            val pages = lenientJson.parseToJsonElement(text).jsonObject["query"]?.jsonObject?.get("pages")?.jsonObject ?: return null
            val info = pages.values.firstOrNull()?.jsonObject?.get("imageinfo")?.jsonArray?.firstOrNull()?.jsonObject ?: return null
            val url = info["url"]?.jsonPrimitive?.contentOrNull ?: return null
            val meta = info["extmetadata"]?.jsonObject
            fun meta(k: String) = meta?.get(k)?.jsonObject?.get("value")?.jsonPrimitive?.contentOrNull
                ?.replace(Regex("<[^>]+>"), "")?.replace(Regex("\\s+"), " ")?.trim()?.ifEmpty { null }
            return Photo(
                thumbUrl = info["thumburl"]?.jsonPrimitive?.contentOrNull ?: url,
                fullUrl = url,
                pageUrl = info["descriptionurl"]?.jsonPrimitive?.contentOrNull ?: url,
                artist = meta("Artist"),
                license = meta("LicenseShortName"),
            )
        }
    }
}
