package io.github.kiwiwhale.kiwimusic.panel

import io.github.kiwiwhale.kiwimusic.lyrics.Lyrics
import io.github.kiwiwhale.kiwimusic.util.Songs

object LyricsWindow {
    /** The current line stands out; the next one is readable, the rest are faint. */
    fun render(lyrics: Lyrics, index: Int): String {
        fun line(i: Int) = lyrics.lines.getOrNull(i)?.text?.take(150)?.let { Songs.plain(it.ifEmpty { "♪" }) } ?: "　"
        return listOf(
            "-# ${if (index >= 2) line(index - 2) else "　"}",
            "-# ${if (index >= 1) line(index - 1) else "　"}",
            "### ${if (index >= 0) line(index) else "♪ ♪ ♪"}",
            line(index + 1),
            "-# ${line(index + 2)}",
        ).joinToString("\n")
    }
}
