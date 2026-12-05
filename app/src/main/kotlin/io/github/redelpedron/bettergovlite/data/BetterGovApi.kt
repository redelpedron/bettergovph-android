package io.github.redelpedron.bettergovlite.data

import io.github.redelpedron.bettergovlite.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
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

    suspend fun search(query: String, limit: Int = 30): List<SearchResult> {
        val request = buildJsonObject {
            put("q", query)
            put("limit", limit)
            putJsonArray("attributesToCrop") { add("description") }
            put("cropLength", 40)
        }
        val body = post("/api/search/indexes/bettergov/search", request.toString())
        val hits = json.parseToJsonElement(body).jsonObject["hits"]?.jsonArray.orEmpty()
        return hits.mapNotNull { hit ->
            val obj = hit as? JsonObject ?: return@mapNotNull null
            // Prefer the cropped description Meilisearch returns in _formatted.
            val formatted = obj["_formatted"] as? JsonObject
            val merged = if (formatted?.get("description") != null) {
                JsonObject(obj + ("description" to formatted.getValue("description")))
            } else {
                obj
            }
            SearchHitMapper.map(merged)
        }.distinctBy { it.id } // LazyColumn keys must be unique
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
