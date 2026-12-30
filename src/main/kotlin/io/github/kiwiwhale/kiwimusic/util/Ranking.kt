package io.github.kiwiwhale.kiwimusic.util

import io.github.kiwiwhale.kiwi.lavalink.model.LavalinkTrack

/** Plain YouTube search puts lyric videos and covers high; move the original up. */
object Ranking {
    private val edits = listOf(
        """lyrics?""", """가사""", """\blive\b""", """\bcover\b""", """remix""", """sped\s*up""", """slowed""",
        """nightcore""", """1\s*hour""", """karaoke""", """instrumental""",
    ).map { Regex(it, RegexOption.IGNORE_CASE) }

    fun order(tracks: List<LavalinkTrack>, query: String): List<LavalinkTrack> = tracks.sortedBy { score(it, query) }

    private fun score(track: LavalinkTrack, query: String): Int {
        // Words the user asked for are not held against a result.
        var score = 2 * edits.count { it.containsMatchIn(track.title) && !it.containsMatchIn(query) }
        if (track.author.endsWith(" - Topic")) score -= 2
        if (track.title.contains("official", ignoreCase = true)) score -= 1
        return score
    }
}
