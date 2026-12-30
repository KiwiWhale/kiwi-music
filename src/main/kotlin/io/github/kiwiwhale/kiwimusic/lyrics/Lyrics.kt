package io.github.kiwiwhale.kiwimusic.lyrics

data class LyricLine(val timeMs: Long, val text: String)

data class Lyrics(
    val lines: List<LyricLine>,      // empty when there is no timing
    val plain: String,
    val source: String,
    val credit: String? = null,      // markdown, shown wherever the lyrics are shown
) {
    val synced get() = lines.isNotEmpty()

    /** Index of the line being sung at [positionMs], or -1 before the first one. */
    fun lineAt(positionMs: Long): Int {
        var low = 0
        var high = lines.size - 1
        var found = -1
        while (low <= high) {
            val mid = (low + high) / 2
            if (lines[mid].timeMs <= positionMs) { found = mid; low = mid + 1 } else high = mid - 1
        }
        return found
    }
}

data class SongQuery(val title: String, val artist: String, val durationSec: Long, val videoId: String?, val aliases: List<String> = emptyList())

