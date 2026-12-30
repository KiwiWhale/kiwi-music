package io.github.kiwiwhale.kiwimusic.lyrics.provider

import io.github.kiwiwhale.kiwimusic.lyrics.Lyrics
import io.github.kiwiwhale.kiwimusic.lyrics.SongQuery
import io.github.kiwiwhale.kiwimusic.lyrics.format.Lrc
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlin.math.abs

/** NetEase Cloud Music's web endpoints: no key, not a published API. Carries many Korean songs. */
class NetEase : LyricsProvider {
    private val base = "https://music.163.com/api"

    override suspend fun find(query: SongQuery): Lyrics? {
        for (name in SongMatch.names(query)) {
            val url = Http.url("$base/search/get", "s" to "$name ${query.title}", "type" to 1, "limit" to 10)
            val result = (Http.json(url) as? JsonObject)?.get("result") as? JsonObject
            val song = (result?.get("songs") as? JsonArray).orEmpty().filterIsInstance<JsonObject>()
                .mapNotNull { song ->
                    val artists = (song["artists"] as? JsonArray).orEmpty().filterIsInstance<JsonObject>()
                        .joinToString(" ") { it.str("name").orEmpty() }
                    SongMatch.rank(query, song.str("name").orEmpty(), artists, song.num("duration")?.div(1000))
                        ?.let { song to it }
                }
                .minByOrNull { it.second }?.first ?: continue
            return lyrics(song, query)
        }
        return null
    }

    private suspend fun lyrics(song: JsonObject, query: SongQuery): Lyrics? {
        val id = song.num("id")?.toLong() ?: return null
        val response = Http.json(Http.url("$base/song/lyric", "id" to id, "lv" to 1)) as? JsonObject
        val text = (response?.get("lrc") as? JsonObject)?.str("lyric") ?: return null
        val lines = sung(text)
        if (lines.isEmpty()) return null
        val length = song.num("duration")?.div(1000)
        val sameCut = query.durationSec <= 0 || length == null || abs(length - query.durationSec) <= 4
        return Lyrics(if (sameCut) lines else emptyList(), lines.joinToString("\n") { it.text }, "NetEase")
    }

    companion object {
        // "作词 : someone" rows open the file and are not lyrics.
        private val credit = Regex("""^[\u4e00-\u9fff\s]{1,10}[:：]""")

        fun sung(text: String) = Lrc.parse(text).filterNot { credit.containsMatchIn(it.text) || "纯音乐" in it.text }
    }
}
