package dev.brahmkshatriya.echo.extension

import dev.brahmkshatriya.echo.Extension
import dev.brahmkshatriya.echo.dsl.extension
import dev.brahmkshatriya.echo.models.toFeedPage

/**
 * Echo Wasm entry point for LRCLIB.
 */
@Extension("echo_lyrics_lrclib")
val echo_lyrics_lrclib = extension {
    val endpoint by settings.text(
        key = LrcLibSource.KEY_ENDPOINT,
        title = "API endpoint",
        default = "",
        summary = "Leave blank for https://lrclib.net/api/",
    )
    val lyricsSettings = LyricsSettings(
        strings = mapOf(LrcLibSource.KEY_ENDPOINT to { endpoint.value }),
        booleans = emptyMap(),
        ints = emptyMap(),
    )
    val source: LyricsSource = LrcLibSource()

    lyrics {
        forTrack { track, _ ->
            source.search(http, track, lyricsSettings).toFeedPage()
        }
        load { lyrics ->
            val loaded = source.load(http, lyrics, lyricsSettings)
            if (loaded.content == null) throw LyricsException("No lyrics available for this candidate")
            loaded
        }
    }
}
