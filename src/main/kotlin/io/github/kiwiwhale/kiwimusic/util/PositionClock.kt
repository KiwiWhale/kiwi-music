package io.github.kiwiwhale.kiwimusic.util

/** Lavalink reports the position about once a second; this fills in the time between. */
class PositionClock(private val now: () -> Long = { System.nanoTime() / 1_000_000 }) {
    private var reported = -1L
    private var seenAt = 0L

    fun position(latest: Long, paused: Boolean): Long {
        val time = now()
        if (latest != reported || paused) {
            reported = latest
            seenAt = time
        }
        // Never run more than a few seconds ahead of a silent server.
        return reported + (time - seenAt).coerceIn(0, 3000)
    }
}
