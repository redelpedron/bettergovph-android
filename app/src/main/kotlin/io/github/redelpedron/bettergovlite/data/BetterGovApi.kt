package io.github.redelpedron.bettergovlite.data

import io.github.redelpedron.bettergovlite.BuildConfig
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import okhttp3.Cache
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

/** Why a call failed, in terms the UI can explain. */
sealed interface ApiError {
    data object Network : ApiError
    data object RateLimited : ApiError
    data class Http(val code: Int) : ApiError
    data object Parse : ApiError

    /** Anything else, such as an unreadable bundled file. */
    data object Unknown : ApiError
}

class ApiException(val error: ApiError, cause: Throwable? = null) : Exception(error.toString(), cause)

/**
 * Client for the public bettergov.ph endpoints.
 *
 * The Worker allows requests without an Origin header (native clients) and
 * rate-limits them to 120 per minute per IP, so the app never polls.
 */
class BetterGovApi(cacheDir: File, private val baseUrl: String = SearchHitMapper.SITE) {

    private val json = Json { ignoreUnknownKeys = true; explicitNulls = false }
    private val jsonType = "application/json".toMediaType()

    private val client = OkHttpClient.Builder()
        .cache(Cache(File(cacheDir, "http"), 5L * 1024 * 1024))
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .addInterceptor { chain ->
            chain.proceed(
                chain.request().newBuilder()
                    .header("User-Agent", "BetterGovPHLite-Android/${BuildConfig.VERSION_NAME}")
                    .header("Accept", "application/json")
                    .build(),
            )
        }
        .build()

    suspend fun forex(): ForexResponse = get("/api/forex") { json.decodeFromString<ForexResponse>(it) }

    /** Cities come back keyed by lowercase name; keep the server's order. */
    suspend fun weather(): List<CityWeather> = get("/api/weather") { text ->
        json.parseToJsonElement(text).jsonObject.values.map { json.decodeFromJsonElement(CityWeather.serializer(), it) }
    }

    /** Site-wide search, as on bettergov.ph/search. */
    suspend fun search(query: String, limit: Int = 30): List<SearchResult> =
        hits(INDEX_MAIN, query, limit, crop = true) { list -> list.mapNotNull(SearchHitMapper::map).distinctBy { it.id } }

    /** Service categories with counts, from the index's facets. */
    suspend fun serviceCategories(): List<ServiceCategory> =
        searchRaw(
            INDEX_MAIN,
            buildJsonObject {
                put("q", "")
                put("limit", 0)
                put("filter", "type = \"service\"")
                putJsonArray("facets") { add("category.name") }
            },
        ) { body ->
            val counts = body["facetDistribution"]?.jsonObject?.get("category.name")?.jsonObject.orEmpty()
            counts.map { (name, count) -> ServiceCategory(name, count.jsonPrimitive.int) }.sortedBy { it.name }
        }

    suspend fun services(category: String, query: String = ""): List<SearchResult> =
        hits(
            INDEX_MAIN, query, 500, crop = false,
            filter = "type = \"service\" AND category.name = ${quote(category)}",
            sort = if (query.isEmpty()) "service:asc" else null,
        ) { list -> list.mapNotNull(SearchHitMapper::map).distinctBy { it.id } }

    data class FloodPage(val items: List<FloodProject>, val total: Int)

    /** Flood control projects matching [query] and [filters], as listed on the site. */
    suspend fun floodSearch(query: String, filters: Flood.Filters, offset: Int = 0, limit: Int = 30): FloodPage =
        searchRaw(
            INDEX_FLOOD,
            buildJsonObject {
                put("q", query)
                put("filter", filters.toFilter())
                put("offset", offset)
                put("limit", limit)
            },
        ) { body ->
            FloodPage(
                items = body.hitObjects().mapNotNull(RecordMappers::floodProject).distinctBy { it.id },
                total = body.totalHits(),
            )
        }

    /** Statistics for a filtered view: the site reads up to 10,000 hits for these, so this asks for only the fields it sums. */
    suspend fun floodStats(query: String, filters: Flood.Filters): Flood.Stats =
        searchRaw(
            INDEX_FLOOD,
            buildJsonObject {
                put("q", query)
                put("filter", filters.toFilter())
                put("limit", 10_000)
                putJsonArray("attributesToRetrieve") { Flood.statsAttributes.forEach { add(it) } }
            },
        ) { body -> Flood.aggregate(body.hitObjects(), body.totalHits()) }

    /** Every project of one contractor (the site reads up to 1,000). */
    suspend fun contractorProjects(name: String): List<FloodProject> =
        searchRaw(
            INDEX_FLOOD,
            buildJsonObject {
                put("q", "")
                put("filter", Flood.Filters().toFilter("Contractor = ${Flood.quote(name)}"))
                put("limit", 1000)
            },
        ) { body -> body.hitObjects().mapNotNull(RecordMappers::floodProject).distinctBy { it.id } }

    /**
     * The contractor's profile from the contractors index, when there is one,
     * with the fields the site shows on a contractor page.
     */
    suspend fun contractorProfile(name: String): DirItem? =
        searchRaw(
            INDEX_CONTRACTORS,
            buildJsonObject {
                put("q", "")
                put("filter", "slug = ${Flood.quote(Flood.slug(name))}")
                put("limit", 1)
            },
        ) { body ->
            body.hitObjects().firstOrNull()?.let { o ->
                OfflineDirectory.toItem(JsonObject(o.filterKeys { it in CONTRACTOR_FIELDS })).copy(title = null)
            }
        }

    private fun JsonObject.hitObjects(): List<JsonObject> = this["hits"]?.jsonArray.orEmpty().filterIsInstance<JsonObject>()

    private fun JsonObject.totalHits(): Int =
        ((this["estimatedTotalHits"] ?: this["totalHits"]) as? kotlinx.serialization.json.JsonPrimitive)?.content?.toIntOrNull() ?: 0

    /** This app's latest GitHub release, for the update check. */
    suspend fun latestRelease(): Updates.Release =
        execute(
            Request.Builder().url(Updates.LATEST_URL)
                .header("X-GitHub-Api-Version", "2022-11-28")
                .get().build(),
            Updates::parseRelease,
        )

    /** Streams [url] into [dest], reporting bytes so far and the total (-1 when unknown). */
    suspend fun download(url: String, dest: File, progress: (Long, Long) -> Unit) = withContext(Dispatchers.IO) {
        // No HTTP cache: an APK is bigger than the whole cache.
        val call = client.newBuilder().cache(null).readTimeout(60, TimeUnit.SECONDS).build()
            .newCall(Request.Builder().url(url).get().build())
        val response = try {
            call.execute()
        } catch (e: IOException) {
            throw ApiException(ApiError.Network, e)
        }
        response.use {
            if (!it.isSuccessful) throw ApiException(ApiError.Http(it.code))
            val total = it.body.contentLength()
            try {
                dest.parentFile?.mkdirs()
                it.body.byteStream().use { input ->
                    dest.outputStream().use { out ->
                        val buf = ByteArray(64 * 1024)
                        var done = 0L
                        while (true) {
                            val n = input.read(buf)
                            if (n < 0) break
                            out.write(buf, 0, n)
                            done += n
                            progress(done, total)
                        }
                    }
                }
            } catch (e: IOException) {
                dest.delete()
                throw ApiException(ApiError.Network, e)
            }
        }
    }

    /** One page of the e.gov.ph news feed that bettergov.ph/news shows. */
    suspend fun news(page: Int, categoryId: Int?): News.Page =
        execute(Request.Builder().url(News.listUrl(page, categoryId)).get().build(), News::parseList)

    suspend fun newsArticle(id: Int): News.Item =
        execute(Request.Builder().url(News.articleUrl(id)).get().build(), News::parseDetail)
            ?: throw ApiException(ApiError.Http(404))

    private suspend fun <T> hits(
        index: String,
        query: String,
        limit: Int,
        crop: Boolean,
        filter: String? = null,
        sort: String? = null,
        map: (List<JsonObject>) -> T,
    ): T =
        searchRaw(
            index,
            buildJsonObject {
                put("q", query)
                put("limit", limit)
                if (filter != null) put("filter", filter)
                if (sort != null) putJsonArray("sort") { add(sort) }
                if (crop) {
                    putJsonArray("attributesToCrop") { add("description") }
                    put("cropLength", 40)
                }
            },
        ) { body ->
            map(
                body.hitObjects().map { obj ->
                    // Prefer the cropped description Meilisearch returns in _formatted.
                    val cropped = (obj["_formatted"] as? JsonObject)?.get("description")
                    if (cropped != null) JsonObject(obj + ("description" to cropped)) else obj
                },
            )
        }

    /** Posts a search and hands the parsed body to [map], all off the main thread. */
    private suspend fun <T> searchRaw(index: String, request: JsonObject, map: (JsonObject) -> T): T =
        post("/api/search/indexes/$index/search", request.toString()) { map(json.parseToJsonElement(it).jsonObject) }

    // Meilisearch filter strings: escape backslashes and quotes inside values.
    private fun quote(value: String) = "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"") + "\""

    companion object {
        const val INDEX_MAIN = "bettergov"
        const val INDEX_FLOOD = "bettergov_flood_control"
        const val INDEX_CONTRACTORS = "contractors"

        private val CONTRACTOR_FIELDS = setOf(
            "description", "address", "phone", "email", "website", "key_personnel", "sec_registration", "license",
        )
    }

    private suspend fun <T> get(path: String, decode: (String) -> T): T =
        execute(Request.Builder().url(baseUrl + path).get().build(), decode)

    private suspend fun <T> post(path: String, body: String, decode: (String) -> T): T =
        execute(Request.Builder().url(baseUrl + path).post(body.toRequestBody(jsonType)).build(), decode)

    /**
     * Runs [request] and [decode]s the body on the IO dispatcher, so parsing
     * and mapping large responses never runs on the main thread.
     */
    private suspend fun <T> execute(request: Request, decode: (String) -> T): T = withContext(Dispatchers.IO) {
        val response = try {
            client.newCall(request).execute()
        } catch (e: IOException) {
            throw ApiException(ApiError.Network, e)
        }
        val text = response.use {
            when {
                it.code == 429 -> throw ApiException(ApiError.RateLimited)
                !it.isSuccessful -> throw ApiException(ApiError.Http(it.code))
                else -> try {
                    it.body.string()
                } catch (e: IOException) {
                    throw ApiException(ApiError.Network, e)
                }
            }
        }
        decode(text)
    }
}

/**
 * Runs [block]. Every failure but cancellation comes back as an
 * [ApiException]: decode failures as [ApiError.Parse], anything unexpected
 * as [ApiError.Unknown], so a bad response never crashes a screen.
 */
suspend fun <T> apiCall(block: suspend () -> T): Result<T> = try {
    Result.success(block())
} catch (e: kotlinx.coroutines.CancellationException) {
    throw e
} catch (e: ApiException) {
    Result.failure(e)
} catch (e: IllegalArgumentException) {
    // kotlinx.serialization throws SerializationException, a subclass of this.
    Result.failure(ApiException(ApiError.Parse, e))
} catch (e: Exception) {
    Result.failure(ApiException(ApiError.Unknown, e))
}

/** The [ApiError] behind a failure from [apiCall]. */
val Throwable.apiError: ApiError get() = (this as? ApiException)?.error ?: ApiError.Unknown
