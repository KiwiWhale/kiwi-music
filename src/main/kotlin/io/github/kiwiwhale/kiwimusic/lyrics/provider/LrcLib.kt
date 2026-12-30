package io.github.kiwiwhale.kiwimusic.lyrics.provider

import io.github.kiwiwhale.kiwimusic.lyrics.Lyrics
import io.github.kiwiwhale.kiwimusic.lyrics.SongQuery

import io.github.kiwiwhale.kiwimusic.lyrics.format.Lrc
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlin.math.abs

/** https://lrclib.net : free, no key. */
class LrcLib : LyricsProvider {
    private val base = "https://lrclib.net/api"

    override suspend fun find(query: SongQuery): Lyrics? {
        val exact = Http.json(
            Http.url("$base/get", "track_name" to query.title, "artist_name" to query.artist,
                "duration" to query.durationSec.takeIf { it > 0 }),
            alsoMissing = setOf(400),   // some titles are refused here; the search below still works
        ) as? JsonObject
        exact?.let { read(it, query) }?.takeIf { it.synced }?.let { return it }

        var plain = exact?.let { read(it, query) }

        // By each of the artist's names, then by the title alone: Korean songs are often filed in English.
        val searches = SongMatch.names(query).map { "q" to "$it ${query.title}" } + ("track_name" to query.title)
        for (search in searches) {
            val found = Http.json(Http.url("$base/search", search)) as? JsonArray
            val best = found.orEmpty().filterIsInstance<JsonObject>()
                .mapNotNull { item ->
                    SongMatch.rank(query, item.str("trackName").orEmpty(), item.str("artistName").orEmpty(), item.num("duration"))
                        ?.let { item to it }
                }
                .sortedWith(compareBy<Pair<JsonObject, Double>> { it.first.str("syncedLyrics") == null }.thenBy { it.second })
                .firstOrNull()?.first
            val lyrics = best?.let { read(it, query) } ?: continue
            if (lyrics.synced) return lyrics
            if (plain == null) plain = lyrics
        }
        return plain
    }

    /** 0 when the length is unknown, so there is nothing to compare. */
    private fun gap(item: JsonObject, query: SongQuery) =
        if (query.durationSec <= 0) 0.0 else abs((item.num("duration") ?: 0.0) - query.durationSec)

    private fun read(item: JsonObject, query: SongQuery): Lyrics? {
        // Timing from a different edit of the song would drift, so drop it.
        val lines = if (gap(item, query) <= 4) item.str("syncedLyrics")?.let(Lrc::parse).orEmpty() else emptyList()
        val plain = item.str("plainLyrics") ?: lines.joinToString("\n") { it.text }
        return if (plain.isBlank()) null else Lyrics(lines, plain, "LRCLIB")
    }
}
