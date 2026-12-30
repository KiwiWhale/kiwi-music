package io.github.kiwiwhale.kiwimusic.util

/**
 * Notices a song that is over when nothing said so: Lavalink only reports a position while it plays.
 * kiwi misses the end event, because Lavalink sends the track back encoded with its end position.
 */
class EndWatch {
    private var last = 0L
    private var furthest = 0L
    private var movedAt = -1L

    fun isOver(now: Long, reported: Long, length: Long?, paused: Boolean): Boolean {
        if (movedAt < 0 || reported != last || paused) {
            last = reported
            if (reported > 0) furthest = reported
            movedAt = now
            return false
        }
        if (furthest == 0L) return false
        val nearEnd = length != null && furthest >= length - 4_000
        // In the middle of a song, wait long enough that buffering is not mistaken for the end.
        return now - movedAt >= if (nearEnd) 3_000 else 15_000
    }
}
