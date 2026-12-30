package io.github.kiwiwhale.kiwimusic.panel

import io.github.kiwiwhale.kiwimusic.util.TimeFormat

/** One monospaced line, so both times and the dot stay aligned. */
object ProgressLine {
    private const val WIDTH = 18

    fun render(position: Long, length: Long?): String {
        if (length == null) return "`${TimeFormat.time(position)}`"
        val at = (position * (WIDTH - 1) / length).toInt().coerceIn(0, WIDTH - 1)
        val line = "━".repeat(at) + "●" + "─".repeat(WIDTH - 1 - at)
        return "`${TimeFormat.time(position)}  $line  ${TimeFormat.time(length)}`"
    }
}
