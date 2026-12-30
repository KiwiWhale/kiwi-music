package io.github.kiwiwhale.kiwimusic.util

import java.net.URI

/** What a user may ask the Lavalink server to open. */
object LinkPolicy {
    private val hosts = setOf(
        "youtube.com", "www.youtube.com", "m.youtube.com", "music.youtube.com", "youtu.be",
        "soundcloud.com", "www.soundcloud.com", "on.soundcloud.com",
    )

    private val foreignHosts = setOf(
        "open.spotify.com", "music.apple.com", "deezer.com", "www.deezer.com", "tidal.com", "listen.tidal.com",
        "music.amazon.com",
    )

    /** A link to a service that cannot be played directly and has to be looked up. */
    fun isForeign(input: String): Boolean {
        val uri = runCatching { URI(input.trim()) }.getOrNull() ?: return false
        return uri.scheme == "https" && uri.host?.lowercase() in foreignHosts
    }

    /** The identifier to load, or null for a link that is not allowed. */
    fun identifier(input: String): String? {
        val text = input.trim()
        if (!Regex("^[a-zA-Z][a-zA-Z0-9+.-]*://.*").matches(text)) return "ytsearch:$text"
        val uri = runCatching { URI(text) }.getOrNull() ?: return null
        return text.takeIf { uri.scheme == "https" && uri.host?.lowercase() in hosts }
    }
}
