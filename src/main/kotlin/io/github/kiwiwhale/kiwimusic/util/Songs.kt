package io.github.kiwiwhale.kiwimusic.util

import io.github.kiwiwhale.kiwi.lavalink.model.LavalinkTrack
import io.github.kiwiwhale.kiwimusic.lyrics.format.TitleCleaner

/** How a track is shown: the song's own name and artist, not the video's title and uploader. */
object Songs {
    private const val ONE_DAY = 86_400_000L

    fun title(track: LavalinkTrack): String = TitleCleaner.clean(track.title, track.author).first.take(100)

    fun artist(track: LavalinkTrack): String = TitleCleaner.clean(track.title, track.author).second.take(100)

    /** Null for streams, and for results where YouTube gave no length (a huge number then). */
    fun length(track: LavalinkTrack): Long? =
        track.length.inWholeMilliseconds.takeIf { !track.isStream && it in 1 until ONE_DAY }

    /** Escapes only what changes the look; escaping "-" or "(" shows the backslash inside links. */
    fun plain(text: String): String =
        text.replace('[', '(').replace(']', ')').replace(Regex("""[\\*_~`|]""")) { "\\" + it.value }

    /** The title as a link, with no preview card. */
    fun link(track: LavalinkTrack): String {
        val name = plain(title(track))
        return track.uri?.let { "[$name](<$it>)" } ?: name
    }
}
