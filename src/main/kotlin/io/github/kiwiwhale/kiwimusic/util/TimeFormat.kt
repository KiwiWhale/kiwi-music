package io.github.kiwiwhale.kiwimusic.util

object TimeFormat {
    fun time(ms: Long): String {
        val s = ms / 1000
        return if (s >= 3600) "%d:%02d:%02d".format(s / 3600, s / 60 % 60, s % 60) else "%d:%02d".format(s / 60, s % 60)
    }

    fun bar(position: Long, length: Long, width: Int = 14): String {
        val at = if (length <= 0) 0 else (position * width / length).toInt().coerceIn(0, width)
        return "▰".repeat(at) + "▱".repeat(width - at)
    }
}
