package io.github.kiwiwhale.kiwimusic.player

import io.github.kiwiwhale.kiwi.annotation.Component
import io.github.kiwiwhale.kiwi.lavalink.Lavalink
import io.github.kiwiwhale.kiwi.lavalink.model.LavalinkTrack
import io.github.kiwiwhale.kiwi.lavalink.model.LoadResult
import io.github.kiwiwhale.kiwimusic.lyrics.format.TitleCleaner
import io.github.kiwiwhale.kiwimusic.util.Songs
import kotlinx.coroutines.CancellationException
import kotlin.math.abs

/** Picks songs nobody asked for by link: the next one for autoplay, or another source for a broken one. */
@Component
class Recommender(private val lavalink: Lavalink) {
    /** A song like [last] whose address and title are not in [played]. */
    suspend fun next(last: LavalinkTrack, played: Set<String>): LavalinkTrack? {
        val id = last.uri?.takeIf { last.source == "youtube" }?.substringAfter("v=", "")?.substringBefore('&')
        val (_, artist) = TitleCleaner.clean(last.title, last.author)
        // YouTube's own mix for the song, then more by the same artist.
        val places = listOfNotNull(
            id?.takeIf { it.isNotEmpty() }?.let { "https://www.youtube.com/watch?v=$it&list=RD$it" },
            "ytmsearch:$artist",
        )
        for (place in places) {
            val found = tracks(place).firstOrNull { track ->
                val length = Songs.length(track) ?: 0
                !track.isStream && length in 60_000..600_000 &&
                    track.uri !in played && key(track) !in played
            }
            if (found != null) return found
        }
        return null
    }

    /** The same song somewhere else, for one that would not play. */
    suspend fun replacement(broken: LavalinkTrack): LavalinkTrack? {
        val (title, artist) = TitleCleaner.clean(broken.title, broken.author)
        val wanted = TitleCleaner.key(title)
        if (wanted.isEmpty()) return null
        for (place in listOf("ytsearch:$artist $title", "scsearch:$artist $title")) {
            val found = tracks(place).firstOrNull { track ->
                val length = Songs.length(broken)
                val other = Songs.length(track)
                // A wrong song is worse than none: same title, about the same length.
                track.uri != broken.uri && wanted in TitleCleaner.key(track.title) &&
                    (length == null || (other != null && abs(length - other) <= 10_000))
            }
            if (found != null) return found
        }
        return null
    }

    fun key(track: LavalinkTrack): String = TitleCleaner.key(TitleCleaner.clean(track.title, track.author).first)

    private suspend fun tracks(identifier: String): List<LavalinkTrack> = try {
        when (val result = lavalink.load(identifier)) {
            is LoadResult.Playlist -> result.tracks
            is LoadResult.Search -> result.tracks
            is LoadResult.Single -> listOf(result.track)
            else -> emptyList()
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        System.err.println("Recommendation failed: ${e.message}")
        emptyList()
    }
}
