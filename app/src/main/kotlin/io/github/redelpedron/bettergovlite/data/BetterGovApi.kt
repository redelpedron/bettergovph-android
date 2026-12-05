package io.github.redelpedron.bettergovlite.data

import io.github.redelpedron.bettergovlite.BuildConfig
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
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
class BetterGovApi(private val cacheDir: File, private val baseUrl: String = SearchHitMapper.SITE) {

    private val json = lenientJson
    private val jsonType = "application/json".toMediaType()

    private val client = OkHttpClient.Builder()
        .cache(Cache(File(cacheDir, "http"), 5L * 1024 * 1024))
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .addInterceptor { chain ->
            chain.proceed(
                chain.request().newBuilder()
                    .header("User-Agent", USER_AGENT)
                    .header("Accept", "application/json")
                    .build(),
            )
        }
        .build()

    /**
     * Exchange rates, with the last copy kept on disk: offline, the kept copy
     * is shown and says when it is from. A copy under 15 minutes old is used
     * as is unless [force] (pull to refresh).
     */
    suspend fun forex(force: Boolean = false): Special.Snapshot<ForexResponse> =
        special(baseUrl + "/api/forex", File(cacheDir, "kept/forex.json"), if (force) 0 else 15 * MINUTE) {
            json.decodeFromString<ForexResponse>(it)
        }

    /** Weather in major cities, kept like [forex]. Cities come back keyed by lowercase name; keep the server's order. */
    suspend fun weather(force: Boolean = false): Special.Snapshot<List<CityWeather>> =
        special(baseUrl + "/api/weather", File(cacheDir, "kept/weather.json"), if (force) 0 else 15 * MINUTE) { text ->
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
            filter = "type = \"service\" AND category.name = ${meiliQuote(category)}",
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
                put("filter", Flood.Filters().toFilter("Contractor = ${meiliQuote(name)}"))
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
                put("filter", "slug = ${meiliQuote(Flood.slug(name))}")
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

    /**
     * This app's latest GitHub release, for the update check. When the API
     * refuses (most often its hourly limit per IP address, shared by every
     * phone behind one mobile network address), the release page's redirect
     * still names the latest tag.
     */
    suspend fun latestRelease(): Updates.Release {
        val api = apiCall {
            execute(
                Request.Builder().url(Updates.LATEST_URL)
                    .header("X-GitHub-Api-Version", "2022-11-28")
                    .get().build(),
                Updates::parseRelease,
            )
        }
        api.getOrNull()?.let { return it }
        val fallback = apiCall { latestFromPage() }
        return fallback.getOrNull() ?: throw api.exceptionOrNull()!!
    }

    private suspend fun latestFromPage(): Updates.Release = withContext(Dispatchers.IO) {
        val call = client.newBuilder().cache(null).followRedirects(false).build()
            .newCall(Request.Builder().url(Updates.LATEST_PAGE).head().build())
        val response = try {
            call.execute()
        } catch (e: IOException) {
            throw ApiException(ApiError.Network, e)
        }
        response.use {
            if (it.code !in 300..399) throw ApiException(if (it.code == 429) ApiError.RateLimited else ApiError.Http(it.code))
            val tag = Updates.tagFromRedirect(it.header("Location")) ?: throw ApiException(ApiError.Parse)
            Updates.releaseFromTag(tag)
        }
    }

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

    /**
     * One page of the e.gov.ph news feed that bettergov.ph/news shows. The
     * first page of each category is kept on disk, so News opens offline
     * with the last copy (and says when it is from); [force] skips a copy
     * under 10 minutes old.
     */
    suspend fun news(page: Int, categoryId: Int?, force: Boolean = false): Special.Snapshot<News.Page> =
        if (page == 1) {
            special(News.listUrl(1, categoryId), File(cacheDir, "kept/news-${categoryId ?: "all"}.json"), if (force) 0 else 10 * MINUTE, News::parseList)
        } else {
            Special.Snapshot(execute(Request.Builder().url(News.listUrl(page, categoryId)).get().build(), News::parseList), System.currentTimeMillis(), Special.Status.Live)
        }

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

    companion object {
        /** Sent with every request; the People's Budget API asks clients to say who they are. */
        val USER_AGENT = "BetterGovPHLite-Android/${BuildConfig.VERSION_NAME} (+https://github.com/redelpedron/bettergovph-android)"
        private const val MINUTE = 60L * 1000
        private const val HOUR = 60 * MINUTE

        const val INDEX_MAIN = "bettergov"
        const val INDEX_FLOOD = "bettergov_flood_control"
        const val INDEX_CONTRACTORS = "contractors"

        private val CONTRACTOR_FIELDS = setOf(
            "description", "address", "phone", "email", "website", "key_personnel", "sec_registration", "license",
        )
    }

    // --- People's Budget API (budget.bettergov.ph/api/v1), CC BY 4.0 ---

    suspend fun gaaNational(): List<Budget.GaaYearTotal> = budget("/gaa", Budget::parseGaaNational)

    suspend fun gaaYear(year: Int): Budget.GaaYearSnapshot = budget("/gaa/years/$year", Budget::parseGaaYear)

    suspend fun gaaDepartment(id: String): Budget.GaaDepartment = budget("/gaa/departments/${enc(id)}", Budget::parseGaaDepartment)

    suspend fun gaaPrograms(id: String, year: Int, query: String, cursor: String?): Budget.ProgramPage {
        val params = buildString {
            append("?year=").append(year).append("&limit=50")
            if (query.isNotBlank()) append("&q=").append(enc(query.trim()))
            if (cursor != null) append("&cursor=").append(enc(cursor))
        }
        return budget("/gaa/departments/${enc(id)}/programs$params", Budget::parseGaaPrograms)
    }

    suspend fun gaaSearch(query: String, year: Int): List<Budget.GaaProgram> =
        budget("/gaa/search?q=${enc(query.trim())}&year=$year&limit=50", Budget::parseGaaSearch)

    suspend fun nepOverview(): Budget.NepOverview = budget("/nep/2027", Budget::parseNepOverview)

    suspend fun nepDepartment(id: String): Budget.NepDepartment = budget("/nep/2027/departments/${enc(id)}", Budget::parseNepDepartment)

    suspend fun hgabOverview() = budget("/hgab/2027", Budget::parseHgabOverview)

    suspend fun hgabProjects(dataset: String, query: String, group: String?, sort: String, offset: Int) = budget(
        buildString {
            append("/hgab/2027/datasets/").append(enc(dataset)).append("/projects?limit=50&offset=").append(offset)
            append("&sort=").append(sort)
            if (query.isNotBlank()) append("&q=").append(enc(query.trim()))
            if (group != null) append("&group=").append(enc(group))
        },
        Budget::parseHgabProjects,
    )

    suspend fun hgabDistricts(query: String, sort: String, offset: Int) = budget(
        buildString {
            append("/hgab/2027/districts?limit=50&offset=").append(offset).append("&sort=").append(sort)
            if (query.isNotBlank()) append("&q=").append(enc(query.trim()))
        },
        Budget::parseHgabDistricts,
    )

    suspend fun hearings(query: String, offset: Int, limit: Int = 50): List<Budget.Hearing> = budget(
        "/hearings?limit=$limit&offset=$offset" + (if (query.isNotBlank()) "&q=" + enc(query.trim()) else ""),
        Budget::parseHearings,
    )

    suspend fun hearingTopics(videoId: String): Budget.HearingRecord =
        budget("/hearings/${enc(videoId)}/topics", Budget::parseHearingTopics)

    private suspend fun <T> budget(path: String, decode: (String) -> T): T =
        execute(Request.Builder().url(Budget.API + path).get().build(), decode)

    private fun enc(s: String): String = java.net.URLEncoder.encode(s, "UTF-8").replace("+", "%20")

    /**
     * Every inserted and adjusted project in the FY2027 House bill, from the
     * People's Budget data host (a few MB). Kept on disk and refreshed at most
     * every 12 hours; the last copy stays readable offline or once the site
     * stops serving it.
     */
    suspend fun budgetChanges(): Special.Snapshot<Budget.ChangesList> =
        special(Budget.CHANGES_JSON, budgetChangesFile, 12 * HOUR, Budget::parseChanges)

    /** Whether to show the "We are not ignorant" entry point. */
    suspend fun budgetChangesAvailability(): Special.Availability = probe(Budget.CHANGES_JSON, budgetChangesFile)

    private val budgetChangesFile get() = File(cacheDir, "special/budget-changes-list.json")

    /**
     * Where the 2027 budget is: the site's stage list, read from its source
     * on GitHub so the tracker moves when the site's does. Null when it can't
     * be read; callers then use the copy bundled in the app.
     */
    suspend fun budgetStages(): Special.Snapshot<Budget.Stages>? = try {
        special(Budget.STAGES_SOURCE, File(cacheDir, "special/budget-stage.ts"), 24 * HOUR) { text ->
            Budget.parseStagesSource(text) ?: throw ApiException(ApiError.Parse)
        }
    } catch (_: ApiException) {
        null
    }

    // --- Public audits (audits.bettergov.ph): COA annual financial reports ---

    /**
     * Nationwide local government figures, kept for a day: the hub reads
     * the last copy offline or once the site stops serving it.
     */
    suspend fun auditsOverview(force: Boolean = false): Special.Snapshot<Audits.Overview> =
        special(Audits.API + "/overview", File(cacheDir, "special/audits/overview.json"), if (force) 0 else 24 * HOUR, Audits::parseOverview)

    /** Local governments matching [query] and [type], largest by assets first (by name when searching). */
    suspend fun auditsLgus(query: String, type: String?, offset: Int, limit: Int = 30): Audits.LguPage = execute(
        Request.Builder().url(
            buildString {
                append(Audits.API).append("/lgus?limit=").append(limit).append("&offset=").append(offset)
                if (query.isNotBlank()) append("&q=").append(enc(query.trim()))
                if (type != null) append("&type=").append(enc(type))
            },
        ).get().build(),
        Audits::parseLgus,
    )

    /** One local government's file for [year] (latest when null), kept per year so an opened one reads offline. */
    suspend fun auditsLgu(slug: String, year: Int?): Special.Snapshot<Audits.LguDossier> {
        val safe = slug.filter { it.isLetterOrDigit() || it == '-' }
        return special(
            Audits.API + "/lgus/" + enc(slug) + (year?.let { "?year=$it" } ?: ""),
            File(cacheDir, "special/audits/lgu/$safe-${year ?: "latest"}.json"),
            12 * HOUR,
            Audits::parseLgu,
        )
    }

    /** National departments with their latest audit figures, kept for a day. */
    suspend fun auditsDepartments(): Special.Snapshot<List<Audits.Department>> =
        special(Audits.NGA_DEPARTMENTS, File(cacheDir, "special/audits/nga-departments.json"), 24 * HOUR, unreadableIsGone = true, Audits::parseDepartments)

    /** One department's audit history (up to a few MB), kept after the first open. */
    suspend fun auditsDepartment(slug: String): Special.Snapshot<Audits.DepartmentFile> {
        val safe = slug.filter { it.isLetterOrDigit() || it == '-' }
        return special(Audits.ngaDepartmentUrl(enc(slug)), File(cacheDir, "special/audits/nga/$safe.json"), 24 * HOUR, unreadableIsGone = true, Audits::parseDepartment)
    }

    /** Whether to show the Public audits entry points: the API answers, or a copy is kept. */
    suspend fun auditsAvailability(): Special.Availability = probe(Audits.API, File(cacheDir, "special/audits/overview.json"))

    /**
     * A time-bound special section's data: [url]'s body, kept in [file].
     * A copy younger than [maxAgeMs] is used as is; otherwise it is fetched
     * again, and the kept copy is returned (as Offline or Archived) when the
     * fetch fails. Only a failure with nothing kept is thrown. With
     * [unreadableIsGone], a body that no longer decodes also falls back to
     * the kept copy, marked Archived.
     */
    private suspend fun <T> special(url: String, file: File, maxAgeMs: Long, decode: (String) -> T): Special.Snapshot<T> =
        special(url, file, maxAgeMs, unreadableIsGone = false, decode)

    private suspend fun <T> special(
        url: String,
        file: File,
        maxAgeMs: Long,
        unreadableIsGone: Boolean,
        decode: (String) -> T,
    ): Special.Snapshot<T> =
        withContext(Dispatchers.IO) {
            val kept = file.takeIf { it.isFile }
            val age = kept?.let { System.currentTimeMillis() - it.lastModified() }
            if (kept != null && age != null && age in 0..maxAgeMs) {
                runCatching { decode(kept.readText()) }.getOrNull()
                    ?.let { return@withContext Special.Snapshot(it, kept.lastModified(), Special.Status.Live) }
            }
            val text = try {
                execute(Request.Builder().url(url).get().build()) { it }
            } catch (e: ApiException) {
                val status = Special.statusAfter(e.error)
                val copy = kept?.let { f -> runCatching { decode(f.readText()) }.getOrNull() }
                if (status != null && copy != null) return@withContext Special.Snapshot(copy, kept.lastModified(), status)
                throw e
            }
            val value = try {
                decode(text)
            } catch (e: Exception) {
                // A site that serves its page shell for a file it no longer has
                // answers 200 with HTML: with [unreadableIsGone], keep the last copy as archived.
                val copy = if (unreadableIsGone) kept?.let { f -> runCatching { decode(f.readText()) }.getOrNull()?.let { it to f.lastModified() } } else null
                if (copy != null) return@withContext Special.Snapshot(copy.first, copy.second, Special.Status.Archived)
                throw e
            }
            file.parentFile?.mkdirs()
            val tmp = File(file.path + ".tmp")
            tmp.writeText(text)
            if (!tmp.renameTo(file)) tmp.delete()
            Special.Snapshot(value, System.currentTimeMillis(), Special.Status.Live)
        }

    /** A HEAD request on [url]: is it still served, and is a copy kept in [file]? */
    private suspend fun probe(url: String, file: File): Special.Availability = withContext(Dispatchers.IO) {
        val served = try {
            client.newCall(Request.Builder().url(url).head().build()).execute().use { r ->
                when {
                    r.isSuccessful -> true
                    Special.isGone(r.code) -> false
                    else -> null
                }
            }
        } catch (_: IOException) {
            null
        }
        Special.availability(served, file.isFile)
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
                // GitHub answers 403 with no calls left in the hour when its limit is reached.
                it.code == 429 || (it.code == 403 && it.header("X-RateLimit-Remaining") == "0") ->
                    throw ApiException(ApiError.RateLimited)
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
