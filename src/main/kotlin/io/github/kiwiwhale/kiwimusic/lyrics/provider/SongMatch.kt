package io.github.kiwiwhale.kiwimusic.lyrics.provider

import io.github.kiwiwhale.kiwimusic.lyrics.SongQuery
import io.github.kiwiwhale.kiwimusic.lyrics.format.TitleCleaner
import kotlin.math.abs

/** Decides whether a search result is the song being played, and which result is closest. */
object SongMatch {
    /** Lower is better; null when it is not this song. */
    fun rank(query: SongQuery, title: String, artist: String, durationSec: Double?): Double? {
        val wanted = TitleCleaner.key(query.title)
        val found = TitleCleaner.key(title)
        if (wanted.isEmpty() || found.isEmpty() || (wanted !in found && found !in wanted)) return null
        val other = TitleCleaner.key(artist)
        val sameArtist = other.isNotEmpty() && names(query).map(TitleCleaner::key)
            .any { it.isNotEmpty() && (it in other || other in it) }
        val gap = if (query.durationSec <= 0 || durationSec == null) null else abs(durationSec - query.durationSec)
        // Without the artist, only the same title at the same length counts.
        if (!sameArtist && (wanted != found || gap == null || gap > 2)) return null
        // "(Japanese Ver.)" and the like lose to the plain title.
        val otherVersion = if (title.trim().equals(query.title.trim(), ignoreCase = true)) 0 else 100
        return (if (sameArtist) 0 else 1000) + otherVersion + (gap ?: 50.0).coerceAtMost(99.0)
    }

    fun names(query: SongQuery): List<String> = (listOf(query.artist) + query.aliases).filter { it.isNotBlank() }.distinct()
}
