package io.github.kiwiwhale.kiwimusic.link

import io.github.kiwiwhale.kiwi.annotation.Component
import io.github.kiwiwhale.kiwimusic.config.MusicConfig
import io.github.kiwiwhale.kiwimusic.lyrics.provider.Http
import io.github.kiwiwhale.kiwimusic.lyrics.provider.str
import io.github.kiwiwhale.kiwimusic.util.LinkPolicy
import io.github.kiwiwhale.kiwimusic.util.quietly
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/**
 * Turns a Spotify, Apple Music, Deezer, Tidal or Amazon Music link into something playable,
 * through Kurl and, failing that, Odesli (song.link).
 */
@Component
class LinkResolver(private val config: MusicConfig) {
    /** An identifier for Lavalink, or null when the song could not be found. */
    suspend fun resolve(link: String): String? {
        var found: String? = null
        if (config.kurlUrl.isNotBlank()) quietly("Kurl") { found = kurl(link) }
        if (found == null) quietly("Odesli") { found = odesli(link) }
        return found
    }

    private suspend fun kurl(link: String): String? {
        val body = buildJsonObject {
            put("url", link)
            put("target_platform", "youtubeMusic")
        }.toString()
        val headers = if (config.kurlKey.isBlank()) emptyMap() else mapOf("X-API-Key" to config.kurlKey)
        val response = Http.json("${config.kurlUrl.trimEnd('/')}/api/kurl", headers, body) as? JsonObject
        val data = response?.get("data") as? JsonObject ?: return null
        return playable(data.str("resolved_url"), data.str("title"), data.str("artist"))
    }

    private suspend fun odesli(link: String): String? {
        val response = Http.json(Http.url("https://api.song.link/v1-alpha.1/links", "url" to link)) as? JsonObject
        val platforms = response?.get("linksByPlatform") as? JsonObject ?: return null
        val match = (platforms["youtubeMusic"] ?: platforms["youtube"]) as? JsonObject
        return playable(match?.str("url"), null, null)
    }

    /** Only a link we would accept from a user. A search page becomes a search of our own. */
    private fun playable(url: String?, title: String?, artist: String?): String? {
        val direct = url?.takeIf { "watch?v=" in it }?.let(LinkPolicy::identifier)
        return direct ?: title?.let { "ytsearch:${artist.orEmpty()} $it".trim() }
    }
}
