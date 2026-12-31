package io.github.kiwiwhale.kiwimusic.lyrics.provider

import io.github.kiwiwhale.kiwimusic.lyrics.Lyrics
import io.github.kiwiwhale.kiwimusic.lyrics.SongQuery
import io.github.kiwiwhale.kiwimusic.lyrics.LyricLine
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject

/** A LyricsPlus server (https://github.com/ibratabian17/LyricsPlus). It gathers from commercial services. */
class LyricsPlus(private val base: String) : LyricsProvider {
    override suspend fun find(query: SongQuery): Lyrics? {
        val url = Http.url("${base.trimEnd('/')}/v2/lyrics/get", "title" to query.title, "artist" to query.artist,
            "duration" to query.durationSec.takeIf { it > 0 })
        return read(Http.json(url) as? JsonObject ?: return null)
    }

    fun read(response: JsonObject): Lyrics? {
        val rows = (response["lyrics"] as? JsonArray).orEmpty().filterIsInstance<JsonObject>()
        val timed = response.str("type") in setOf("Word", "Line")
        val lines = if (timed) rows.mapNotNull { row ->
            row.num("time")?.let { LyricLine(it.toLong(), row.str("text").orEmpty().trim()) }
        } else emptyList()
        val plain = rows.joinToString("\n") { it.str("text").orEmpty().trim() }
        return if (plain.isBlank()) null else Lyrics(lines, plain, "LyricsPlus")
    }
}
