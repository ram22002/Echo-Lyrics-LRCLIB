package dev.brahmkshatriya.echo.extension

import io.ktor.client.HttpClient
import io.ktor.client.request.header
import io.ktor.client.request.request
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.contentType
import io.ktor.http.encodeURLParameter
import io.ktor.http.isSuccess
import kotlinx.coroutines.delay
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.longOrNull
import kotlin.time.TimeMark
import kotlin.time.TimeSource

/**
 * Thrown when a request fails in a way the user should see (non-2xx, malformed body).
 * Echo turns it into a row level error and keeps the previously cached lyrics.
 */
internal class HttpException(
    val code: Int,
    val url: String,
    val body: String,
) : Exception("HTTP \$code for \$url")

/** The provider has no lyrics for this candidate anymore. */
internal class LyricsException(message: String) : Exception(message)

/**
 * Small HTTP facade backed by Echo's sandboxed Ktor HttpClient.
 */
internal object Http {

    const val NAME = "LRCLIB"
    const val VERSION = "1.1.1"
    const val UA = "\$NAME/\$VERSION (Echo lyrics extension; +https://github.com/ram22002/Echo-Lyrics-LRCLIB)"

    val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        explicitNulls = false
    }

    suspend fun get(client: HttpClient, url: String, headers: Map<String, String> = emptyMap()): String =
        execute(client, url, headers, null, null, HttpMethod.Get)

    suspend fun postForm(
        client: HttpClient,
        url: String,
        body: String,
        headers: Map<String, String> = emptyMap(),
    ): String = execute(client, url, headers, body, ContentType.Application.FormUrlEncoded, HttpMethod.Post)

    suspend fun postJson(
        client: HttpClient,
        url: String,
        body: String,
        headers: Map<String, String> = emptyMap(),
    ): String = execute(client, url, headers, body, ContentType.Application.Json, HttpMethod.Post)

    private suspend fun execute(
        client: HttpClient,
        url: String,
        headers: Map<String, String>,
        body: String?,
        contentType: ContentType?,
        method: HttpMethod,
    ): String {
        val response = client.request(url) {
            this.method = method
            header(HttpHeaders.UserAgent, UA)
            for ((key, value) in headers) header(key, value)
            if (body != null) {
                if (contentType != null) contentType(contentType)
                setBody(body)
            }
        }
        val text = response.bodyAsText()
        if (!response.status.isSuccess()) throw HttpException(response.status.value, url, text)
        return text
    }

    fun json(text: String): JsonElement = json.parseToJsonElement(text)

    /** Percent-encodes a query value with %20 for spaces. */
    fun encode(value: String): String = value.encodeURLParameter(spaceToPlus = false)
}

/** Minimum interval between two requests to the same upstream. */
internal class Throttle(private val minIntervalMs: Long) {
    private var lastMark: TimeMark? = null

    suspend fun await() {
        val prev = lastMark
        if (prev != null) {
            val wait = minIntervalMs - prev.elapsedNow().inWholeMilliseconds
            if (wait > 0) delay(wait)
        }
        lastMark = TimeSource.Monotonic.markNow()
    }
}

// ---- tolerant JSON accessors -------------------------------------------------------------

internal fun JsonElement?.obj(): JsonObject? = this as? JsonObject

internal fun JsonObject?.obj(key: String): JsonObject? = this?.get(key).obj()

internal fun JsonObject?.arr(key: String): JsonArray? = this?.get(key) as? JsonArray

internal fun JsonObject?.str(key: String): String? =
    (this?.get(key) as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() }

internal fun JsonObject?.long(key: String): Long? = (this?.get(key) as? JsonPrimitive)?.longOrNull

internal fun JsonObject?.dbl(key: String): Double? = (this?.get(key) as? JsonPrimitive)?.doubleOrNull

internal fun JsonObject?.bool(key: String): Boolean? = (this?.get(key) as? JsonPrimitive)?.booleanOrNull

internal fun JsonObject?.firstArrayItem(key: String): JsonObject? = this?.arr(key)?.firstOrNull().obj()

internal fun JsonArray?.objects(): List<JsonObject> =
    this?.mapNotNull { it as? JsonObject } ?: emptyList()

internal fun JsonArray?.strings(): List<String> =
    this?.mapNotNull { (it as? JsonPrimitive)?.contentOrNull } ?: emptyList()

/** Decodes the four HTML entities that actually occur in lyric payloads. */
internal fun decodeEntities(text: String): String = text
    .replace("&amp;", "&")
    .replace("&lt;", "<")
    .replace("&gt;", ">")
    .replace("&quot;", "\"")
    .replace("&#39;", "'")
    .replace("&apos;", "'")
    .replace("&nbsp;", " ")
