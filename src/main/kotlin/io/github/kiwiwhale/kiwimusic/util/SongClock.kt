package io.github.kiwiwhale.kiwimusic.util

/** Music videos have intros and skits that the song, and so its lyric file, does not have. */
object SongClock {
    /** Where in the song a point of the video is, given the stretches without music. */
    fun songTime(videoMs: Long, silent: List<LongRange>): Long =
        videoMs - silent.sumOf { (minOf(videoMs, it.last) - it.first).coerceAtLeast(0) }

    fun total(silent: List<LongRange>): Long = silent.sumOf { it.last - it.first }
}
