package io.github.kiwiwhale.kiwimusic.config

import io.github.kiwiwhale.kiwi.annotation.Config

/** `music.*` settings, or MUSIC_* in .env. */
@Config("music")
data class MusicConfig(
    val simpMusic: Boolean = true,
    val betterLyrics: Boolean = false,
    val betterLyricsUrl: String = "https://api.betterlyrics.org",
    val betterLyricsKey: String = "",
    /** A LyricsPlus server. Empty turns it off. */
    val lyricsPlusUrl: String = "",
    /** NetEase Cloud Music, asked last. An unofficial endpoint. */
    val netEase: Boolean = true,
    /** A Kurl server, for Spotify and Apple Music links. Empty skips to Odesli. */
    val kurlUrl: String = "https://kurl-api.fromlost.com",
    val kurlKey: String = "",
    /** Set the bot's description, avatar and banner at startup. */
    val applyProfile: Boolean = true,
)
