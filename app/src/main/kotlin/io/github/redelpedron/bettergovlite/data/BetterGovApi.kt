package io.github.redelpedron.bettergovlite.data

import io.github.redelpedron.bettergovlite.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.add
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import okhttp3.Cache
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.MediaType.Companion.toMediaType
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit

/** Why a call failed, in terms the UI can explain. */
sealed interface ApiError {
    data object Network : ApiError
    data object RateLimited : ApiError
    data class Http(val code: Int) : ApiError
    data object Parse : ApiError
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

    suspend fun forex(): ForexResponse = json.decodeFromString(get("/api/forex"))

    /** Cities come back keyed by lowercase name; keep the server's order. */
    suspend fun weather(): List<CityWeather> {
        val body = json.parseToJsonElement(get("/api/weather")).jsonObject
        return body.values.map { json.decodeFromJsonElement(CityWeather.serializer(), it) }
    }

    /** Site-wide search, as on bettergov.ph/search. */
    suspend fun search(query: String, limit: Int = 30): List<SearchResult> =
        hits(INDEX_MAIN, query, limit, crop = true).mapNotNull(SearchHitMapper::map).distinctBy { it.id }

    /** Service categories with counts, from the index's facets. */
    suspend fun serviceCategories(): List<ServiceCategory> {
        val body = searchRaw(
            INDEX_MAIN,
            buildJsonObject {
                put("q", "")
                put("limit", 0)
                put("filter", "type = \"service\"")
                putJsonArray("facets") { add("category.name") }
            },
        )
        val counts = body["facetDistribution"]?.jsonObject?.get("category.name")?.jsonObject.orEmpty()
        return counts.map { (name, count) -> ServiceCategory(name, count.jsonPrimitive.int) }
            .sortedBy { it.name }
    }

    suspend fun services(category: String, query: String = ""): List<SearchResult> =
        hits(
            INDEX_MAIN, query, 500, crop = false,
            filter = "type = \"service\" AND category.name = ${quote(category)}",
            sort = if (query.isEmpty()) "service:asc" else null,
        ).mapNotNull(SearchHitMapper::map).distinctBy { it.id }

    data class FloodPage(val items: List<FloodProject>, val total: Int)

    /** Flood control projects matching [query] and [filters], as listed on the site. */
    suspend fun floodSearch(query: String, filters: Flood.Filters, offset: Int = 0, limit: Int = 30): FloodPage {
        val body = searchRaw(
            INDEX_FLOOD,
            buildJsonObject {
                put("q", query)
                put("filter", filters.toFilter())
                put("offset", offset)
                put("limit", limit)
            },
        )
        return FloodPage(
            items = body.hitObjects().mapNotNull(RecordMappers::floodProject).distinctBy { it.id },
            total = body.totalHits(),
        )
    }

    /** Statistics for a filtered view: the site reads up to 10,000 hits for these, so this asks for only the fields it sums. */
    suspend fun floodStats(query: String, filters: Flood.Filters): Flood.Stats {
        val body = searchRaw(
            INDEX_FLOOD,
            buildJsonObject {
                put("q", query)
                put("filter", filters.toFilter())
                put("limit", 10_000)
                putJsonArray("attributesToRetrieve") { Flood.statsAttributes.forEach { add(it) } }
            },
        )
        return Flood.aggregate(body.hitObjects(), body.totalHits())
    }

    /** Every project of one contractor (the site reads up to 1,000). */
    suspend fun contractorProjects(name: String): List<FloodProject> =
        searchRaw(
            INDEX_FLOOD,
            buildJsonObject {
                put("q", "")
                put("filter", Flood.Filters().toFilter("Contractor = ${Flood.quote(name)}"))
                put("limit", 1000)
            },
        ).hitObjects().mapNotNull(RecordMappers::floodProject).distinctBy { it.id }

    /** The contractor's profile from the contractors index, when there is one. */
    suspend fun contractorProfile(name: String): JsonObject? =
        searchRaw(
            INDEX_CONTRACTORS,
            buildJsonObject {
                put("q", "")
                put("filter", "slug = ${Flood.quote(Flood.slug(name))}")
                put("limit", 1)
            },
        ).hitObjects().firstOrNull()

    private fun JsonObject.hitObjects(): List<JsonObject> = this["hits"]?.jsonArray.orEmpty().filterIsInstance<JsonObject>()

    private fun JsonObject.totalHits(): Int =
        ((this["estimatedTotalHits"] ?: this["totalHits"]) as? kotlinx.serialization.json.JsonPrimitive)?.content?.toIntOrNull() ?: 0

    /** This app's latest GitHub release, for the update check. */
    suspend fun latestRelease(): Updates.Release =
        Updates.parseRelease(
            execute(
                Request.Builder().url(Updates.LATEST_URL)
                    .header("X-GitHub-Api-Version", "2022-11-28")
                    .get().build(),
            ),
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
        News.parseList(execute(Request.Builder().url(News.listUrl(page, categoryId)).get().build()))

    suspend fun newsArticle(id: Int): News.Item =
        News.parseDetail(execute(Request.Builder().url(News.articleUrl(id)).get().build()))
            ?: throw ApiException(ApiError.Http(404))

    private suspend fun hits(
        index: String,
        query: String,
        limit: Int,
        crop: Boolean,
        filter: String? = null,
        sort: String? = null,
    ): List<JsonObject> {
        val body = searchRaw(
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
        )
        return body["hits"]?.jsonArray.orEmpty().mapNotNull { hit ->
            val obj = hit as? JsonObject ?: return@mapNotNull null
            // Prefer the cropped description Meilisearch returns in _formatted.
            val cropped = (obj["_formatted"] as? JsonObject)?.get("description")
            if (cropped != null) JsonObject(obj + ("description" to cropped)) else obj
        }
    }

    private suspend fun searchRaw(index: String, request: JsonObject): JsonObject =
        json.parseToJsonElement(post("/api/search/indexes/$index/search", request.toString())).jsonObject

    // Meilisearch filter strings: escape backslashes and quotes inside values.
    private fun quote(value: String) = "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"") + "\""

    companion object {
        const val INDEX_MAIN = "bettergov"
        const val INDEX_FLOOD = "bettergov_flood_control"
        const val INDEX_CONTRACTORS = "contractors"
    }

    private suspend fun get(path: String): String =
        execute(Request.Builder().url(baseUrl + path).get().build())

    private suspend fun post(path: String, body: String): String =
        execute(Request.Builder().url(baseUrl + path).post(body.toRequestBody(jsonType)).build())

    private suspend fun execute(request: Request): String = withContext(Dispatchers.IO) {
        val response = try {
            client.newCall(request).execute()
        } catch (e: IOException) {
            throw ApiException(ApiError.Network, e)
        }
        response.use {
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
    }
}

/** Runs [block], turning decode failures into [ApiError.Parse]. */
suspend fun <T> apiCall(block: suspend () -> T): Result<T> = try {
    Result.success(block())
} catch (e: ApiException) {
    Result.failure(e)
} catch (e: kotlinx.coroutines.CancellationException) {
    throw e
} catch (e: IllegalArgumentException) {
    // kotlinx.serialization throws SerializationException, a subclass of this.
    Result.failure(ApiException(ApiError.Parse, e))
}
