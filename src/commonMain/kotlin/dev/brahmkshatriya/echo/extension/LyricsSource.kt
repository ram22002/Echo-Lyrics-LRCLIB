package dev.brahmkshatriya.echo.extension

import dev.brahmkshatriya.echo.models.Lyrics
import dev.brahmkshatriya.echo.models.Track
import io.ktor.client.HttpClient

internal class LyricsSettings(
    private val strings: Map<String, () -> String> = emptyMap(),
    private val booleans: Map<String, () -> Boolean> = emptyMap(),
    private val ints: Map<String, () -> Int> = emptyMap(),
) {
    fun getString(key: String): String? = strings[key]?.invoke()
    fun getBoolean(key: String): Boolean = booleans[key]?.invoke() ?: false
    fun getInt(key: String): Int? = ints[key]?.invoke()
}

/** The provider half of an extension: candidate discovery plus loading one candidate. */
internal interface LyricsSource {
    suspend fun search(http: HttpClient, track: Track, settings: LyricsSettings?): List<Lyrics>
    suspend fun load(http: HttpClient, lyrics: Lyrics, settings: LyricsSettings?): Lyrics
}

/** Builds the timed/word-by-word payload Echo renders. */
internal fun timed(lines: List<Line>, wordLevel: Boolean): Lyrics.Content {
    if (wordLevel) {
        val words = lines.map { line ->
            val source = if (line.words.size > 1) {
                line.words.map { Lyrics.TimedToken(it.text, it.startMs, it.endMs) }
            } else {
                listOf(Lyrics.TimedToken(line.text, line.startMs, line.endMs))
            }
            Lyrics.WordsLyric(line.startMs, line.endMs, source)
        }
        if (words.any { it.tokens.size > 1 }) return Lyrics.Word(words)
    }
    return Lyrics.Line(lines.map { Lyrics.LineLyric(it.startMs, it.endMs, it.text) })
}

internal fun plain(text: String): Lyrics.Content = Lyrics.Simple(text)

/** Stable, collision free candidate id used by Echo's on-disk cache. */
internal fun candidateId(vararg parts: Any?): String =
    parts.joinToString("|") { it?.toString().orEmpty() }.hashCode().toString()

internal fun Track.query(): Candidate = toCandidate()
