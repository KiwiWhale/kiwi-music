package io.github.kiwiwhale.kiwimusic.lyrics.provider

import io.github.kiwiwhale.kiwimusic.lyrics.Lyrics
import io.github.kiwiwhale.kiwimusic.lyrics.SongQuery

fun interface LyricsProvider {
    /** Null when this provider has nothing. Throws when it could not be asked. */
    suspend fun find(query: SongQuery): Lyrics?
}
