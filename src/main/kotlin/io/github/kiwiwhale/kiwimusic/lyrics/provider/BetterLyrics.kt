package io.github.kiwiwhale.kiwimusic.lyrics.provider

import io.github.kiwiwhale.kiwimusic.lyrics.Lyrics
import io.github.kiwiwhale.kiwimusic.lyrics.SongQuery
import io.github.kiwiwhale.kiwimusic.lyrics.format.Ttml
import kotlinx.serialization.json.JsonObject

/** Without a key only songs already in its cache are answered. */
class BetterLyrics(private val base: String, private val key: String) : LyricsProvider {
    override suspend fun find(query: SongQuery): Lyrics? {
        val url = Http.url("${base.trimEnd('/')}/getLyrics", "a" to query.artist, "s" to query.title)
        val headers = if (key.isBlank()) emptyMap() else mapOf("X-API-Key" to key)
        val response = Http.json(url, headers, alsoMissing = if (key.isBlank()) setOf(401, 403) else emptySet())
        val lines = (response as? JsonObject)?.str("ttml")?.let(Ttml::parse).orEmpty()
        return if (lines.isEmpty()) null
        else Lyrics(lines, lines.joinToString("\n") { it.text }, "Better Lyrics", "Lyrics from [Better Lyrics](<https://betterlyrics.org>)")
    }
}
