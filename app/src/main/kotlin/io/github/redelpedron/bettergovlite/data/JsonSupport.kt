package io.github.redelpedron.bettergovlite.data

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/** The parser for bettergov.ph's files and APIs: unknown keys are skipped, missing nullable fields read as null. */
internal val lenientJson = Json { ignoreUnknownKeys = true; explicitNulls = false }

/** A trimmed, non-empty string field; numbers, booleans and null don't count. */
internal fun JsonObject.string(key: String): String? {
    val element = this[key] as? JsonPrimitive ?: return null
    if (!element.isString) return null
    return element.content.trim().ifEmpty { null }
}

/** A trimmed, non-empty scalar field as text: strings and numbers alike, never null or "null". */
internal fun JsonObject.scalar(key: String): String? =
    (this[key] as? JsonPrimitive)?.content?.trim()?.takeIf { it.isNotEmpty() && it != "null" }

/** [value] as a Meilisearch filter value: quoted, with backslashes and quotes escaped. */
internal fun meiliQuote(value: String): String = "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"") + "\""
