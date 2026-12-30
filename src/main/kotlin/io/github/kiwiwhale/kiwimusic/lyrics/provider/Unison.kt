package io.github.kiwiwhale.kiwimusic.lyrics.provider

import io.github.kiwiwhale.kiwimusic.lyrics.Lyrics
import io.github.kiwiwhale.kiwimusic.lyrics.SongQuery

import io.github.kiwiwhale.kiwimusic.lyrics.format.Lrc
import io.github.kiwiwhale.kiwimusic.lyrics.format.Ttml
import kotlinx.serialization.json.JsonObject

/** https://docs.betterlyrics.org/unison : reads need no key, but the credit must be visible. */
class Unison : LyricsProvider {
    private val base = "https://unison.betterlyrics.org"

    override suspend fun find(query: SongQuery): Lyrics? {
        val byVideo = query.videoId?.let { fetch(Http.url("$base/lyrics", "v" to it), query) }
        return byVideo ?: fetch(
            Http.url("$base/lyrics", "song" to query.title, "artist" to query.artist, "duration" to query.durationSec.takeIf { it > 0 }),
            query,
        )
    }

    private suspend fun fetch(url: String, query: SongQuery): Lyrics? {
        val data = (Http.json(url) as? JsonObject)?.get("data") as? JsonObject ?: return null
        val text = data.str("lyrics") ?: return null
        val lines = when (data.str("format")) {
            "lrc" -> Lrc.parse(text)
            "ttml" -> Ttml.parse(text)
            else -> emptyList()
        }
        val plain = if (data.str("format") == "plain") text else lines.joinToString("\n") { it.text }
        if (plain.isBlank()) return null

        val video = data.str("videoId") ?: query.videoId
        val submitter = data["submitter"] as? JsonObject
        val name = submitter?.str("displayName")
        val key = submitter?.str("keyId")
        val credit = buildString {
            append(if (video != null) "[Lyrics from Unison](<$base/song/$video>)" else "Lyrics from Unison")
            if (name != null && key != null) append(" · [${name.replace(Regex("[\\[\\]]"), "")}](<$base/curator/$key>)")
        }
        return Lyrics(lines, plain, "Unison", credit)
    }
}
