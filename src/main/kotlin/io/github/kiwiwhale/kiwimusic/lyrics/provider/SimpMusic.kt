package io.github.kiwiwhale.kiwimusic.lyrics.provider

import io.github.kiwiwhale.kiwimusic.lyrics.Lyrics
import io.github.kiwiwhale.kiwimusic.lyrics.SongQuery
import io.github.kiwiwhale.kiwimusic.lyrics.format.Lrc
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlin.math.abs

/** SimpMusic's community database, looked up by YouTube video id. 30 requests a minute. */
class SimpMusic : LyricsProvider {
    @Volatile private var refused = false

    override suspend fun find(query: SongQuery): Lyrics? {
        if (refused) return null
        val id = query.videoId?.takeIf { it.matches(Regex("[A-Za-z0-9_-]{11}")) } ?: return null
        val response = try {
            Http.json("https://api-lyrics.simpmusic.org/v1/$id") as? JsonObject
        } catch (e: HttpStatusException) {
            if (e.status != 401 && e.status != 403) throw e
            // The server does not want us: stop asking instead of failing on every song.
            refused = true
            println("[가사] SimpMusic이 요청을 거절해서(HTTP ${e.status}) 다시 켤 때까지 건너뜁니다.")
            null
        }
        val entry = (response?.get("data") as? JsonArray).orEmpty().filterIsInstance<JsonObject>()
            .maxByOrNull { it.num("vote") ?: 0.0 } ?: return null
        val sameCut = entry.num("durationSeconds")?.let { query.durationSec <= 0 || abs(it - query.durationSec) <= 4 } ?: true
        val lines = if (sameCut) entry.str("syncedLyrics")?.let(Lrc::parse).orEmpty() else emptyList()
        val plain = entry.str("plainLyric") ?: lines.joinToString("\n") { it.text }
        return if (plain.isBlank()) null else Lyrics(lines, plain, "SimpMusic")
    }
}
