plugins {
    id("dev.brahmkshatriya.echo.wasm") version "1.1.1"
}

echoExtensionRepo {
    packageId = "dev.brahmkshatriya.echo.extension.echo_lyrics_lrclib"
    version = "1.1.1"
    versionCode = 2
    minEchoVersion = "0.1.0"
    author("ram22002", "https://github.com/ram22002")
    repoUrl = "https://github.com/ram22002/Echo-Lyrics-LRCLIB"
    license = "GPL-3.0"

    extension("echo_lyrics_lrclib") {
        name = "LRCLIB"
        description = "Synced and plain lyrics from LRCLIB, the open lyrics database."
        icon = "icon.png"
        tags("lyrics")

        permissions {
            http("lrclib.net")
        }
    }
}
