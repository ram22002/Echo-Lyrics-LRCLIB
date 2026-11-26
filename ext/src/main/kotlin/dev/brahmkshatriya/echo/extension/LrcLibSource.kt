package dev.brahmkshatriya.echo.extension

import dev.brahmkshatriya.echo.common.models.Lyrics
import dev.brahmkshatriya.echo.common.models.Track
import dev.brahmkshatriya.echo.common.settings.Setting
import dev.brahmkshatriya.echo.common.settings.SettingTextInput
import dev.brahmkshatriya.echo.common.settings.Settings
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject

/**
 * LRCLIB (https://lrclib.net/docs). Public API, no account, no token. The optional
 * LRCLIB asks clients to identify themselves with a User-Agent; no key or token is used,
 * and no third party's registered app id is borrowed (that quota is not ours to spend).
 */
internal class LrcLibSource : LyricsSource {

    private val throttle = Throttle(250)

    override suspend fun search(track: Track, settings: Settings?): List<Lyrics> {
        val query = track.query()
        if (query.title.isBlank()) return emptyList()
        val base = baseUrl(settings)
        val records = LinkedHashMap<Long, LrcLibRecord>()

        // Exact endpoint first: it carries the best timings, but 404s on any metadata drift.
        val exact = buildString {
            append(base).append("get?track_name=").append(Http.encode(track.title))
            append("&artist_name=").append(Http.encode(query.artist))
            if (query.album.isNotBlank()) append("&album_name=").append(Http.encode(query.album))
            if (query.durationSec > 0) append("&duration=").append(query.durationSec)
        }
        runCatching {
            throttle.await()
            Http.get(exact, HEADERS)
        }.onSuccess { body ->
            runCatching { Http.json(body) }.getOrNull().obj()?.let { obj ->
                parseRecord(obj)?.let { records[it.id] = it }
            }
        }

        runCatching {
            throttle.await()
            Http.get("$base" + "search?track_name=" + Http.encode(track.title) +
                "&artist_name=" + Http.encode(query.artist), HEADERS)
        }.onSuccess { body ->
            (runCatching { Http.json(body) }.getOrNull() as? JsonArray)?.objects()?.forEach { obj ->
                parseRecord(obj)?.let { records[it.id] = it }
            }
        }

        return records.values
            .filter { Match.accept(query, it.candidate) }
            .sortedWith(
                compareByDescending<LrcLibRecord> { if (it.syncText != null) 1 else 0 }
                    .thenByDescending { Match.score(query, it.candidate) },
            )
            .take(MAX_CANDIDATES)
            .map { it.asLyrics() }
    }

    override suspend fun load(lyrics: Lyrics, settings: Settings?): Lyrics {
        val id = lyrics.extras["id"]?.toLongOrNull()
            ?: throw LyricsException("LRCLIB candidate is missing its record id")
        val base = baseUrl(settings)
        throttle.await()
        val body = try {
            Http.get("$base" + "get/" + id, HEADERS)
        } catch (error: HttpException) {
            if (error.code == 404) throw LyricsException("LRCLIB no longer has this record")
            throw error
        }
        val record = parseRecord(Http.json(body).obj() ?: throw LyricsException("Empty LRCLIB response"))
            ?: throw LyricsException("LRCLIB returned no lyrics for this record")
        val payload = record.payload() ?: throw LyricsException("LRCLIB record has no lyrics")
        return lyrics.copy(lyrics = payload)
    }

    private fun baseUrl(settings: Settings?): String {
        val override = settings?.getString(KEY_ENDPOINT)?.trim().orEmpty()
        val base = override.ifEmpty { BASE_URL }
        return if (base.endsWith("/")) base else "$base/"
    }

    private fun LrcLibRecord.payload(): Lyrics.Lyric? {
        syncText?.let { text ->
            val lines = Lrc.parse(text)
            if (lines.isNotEmpty()) {
                return timed(lines, wordLevel = lines.any { it.words.size > 1 })
            }
        }
        plainText?.let { text ->
            val lines = Lrc.parsePlain(text)
            if (lines.isNotEmpty()) return plain(lines.joinToString("\n"))
        }
        return null
    }

    private fun LrcLibRecord.asLyrics(): Lyrics = Lyrics(
        id = "lrclib:$id",
        title = candidate.title,
        subtitle = buildString {
            append(candidate.artist.ifBlank { "unknown artist" })
            append(" • ")
            append(if (syncText != null) "synced" else "plain")
        },
        lyrics = null,
        extras = mapOf("id" to id.toString()),
    )

    companion object {
        const val KEY_ENDPOINT = "endpoint"
        private const val BASE_URL = "https://lrclib.net/api/"
        private const val MAX_CANDIDATES = 5
        private val HEADERS = mapOf("Accept" to "application/json")

        fun settings(): List<Setting> = listOf(
            SettingTextInput(
                title = "API endpoint",
                key = KEY_ENDPOINT,
                summary = "Leave blank for https://lrclib.net/api/",
                defaultValue = "",
            ),
        )
    }
}

internal data class LrcLibRecord(
    val id: Long,
    val candidate: Candidate,
    val syncText: String?,
    val plainText: String?,
)

internal fun parseRecord(obj: JsonObject): LrcLibRecord? {
    if (obj.bool("instrumental") == true) return null
    val id = obj.long("id") ?: return null
    val title = obj.str("trackName") ?: obj.str("name") ?: return null
    val artist = obj.str("artistName").orEmpty()
    val duration = obj.dbl("duration")?.toLong() ?: 0L
    return LrcLibRecord(
        id = id,
        candidate = Candidate(title, artist, obj.str("albumName").orEmpty(), duration),
        syncText = obj.str("syncedLyrics"),
        plainText = obj.str("plainLyrics"),
    )
}
