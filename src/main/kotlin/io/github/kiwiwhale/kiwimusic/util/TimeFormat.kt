package io.github.kiwiwhale.kiwimusic.util

object TimeFormat {
    fun time(ms: Long): String {
        val s = ms / 1000
        return if (s >= 3600) "%d:%02d:%02d".format(s / 3600, s / 60 % 60, s % 60) else "%d:%02d".format(s / 60, s % 60)
    }

    fun bar(position: Long, length: Long, width: Int = 14): String {
        val at = if (length <= 0) 0 else (position * width / length).toInt().coerceIn(0, width)
        // One struck-through stretch of blank letters draws a line with no joints.
        // An empty stretch would show as bare "~~~~", so it is left out.
        fun line(cells: Int) = if (cells > 0) "~~${"\u3164".repeat(cells)}~~" else ""
        return line(at) + "●" + line(width - at)
    }
}
