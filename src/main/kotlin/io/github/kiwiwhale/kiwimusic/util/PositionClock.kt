package io.github.kiwiwhale.kiwimusic.util

/**
 * Where the song is. Lavalink's reports set the clock; between them, and if none come at all,
 * it runs on its own.
 */
class PositionClock(private val now: () -> Long = { System.nanoTime() / 1_000_000 }) {
    private var reported = -1L
    private var base = 0L
    private var since = 0L
    private var held = false

    fun position(latest: Long, paused: Boolean): Long {
        val time = now()
        if (latest != reported) {
            reported = latest
            base = latest
            since = time
        } else if (paused && !held) {
            base += time - since
        } else if (!paused && held) {
            since = time
        }
        held = paused
        return if (paused) base else base + (time - since)
    }

    /** A new song or a seek: start over from [to] without waiting to be told. */
    fun jump(to: Long) {
        reported = to
        base = to
        since = now()
    }
}
