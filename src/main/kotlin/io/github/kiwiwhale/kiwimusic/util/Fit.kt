package io.github.kiwiwhale.kiwimusic.util

/** Keeps text to one row, so the panel keeps its height. Hangul and other CJK count double. */
object Fit {
    private fun width(c: Char) = if (c.code in 0x1100..0x11FF || c.code in 0x2E80..0xD7A3 || c.code in 0xF900..0xFF60) 2 else 1

    fun cut(text: String, max: Int): String {
        if (text.sumOf(::width) <= max) return text
        var used = 1
        return text.takeWhile { used += width(it); used <= max }.trimEnd() + "…"
    }

    /** Splits a long line over two rows, at a space where there is one. */
    fun two(text: String, max: Int): Pair<String, String> {
        if (text.sumOf(::width) <= max) return text to ""
        var used = 0
        val end = text.takeWhile { used += width(it); used <= max }.length
        val space = text.lastIndexOf(' ', end)
        val at = if (space > end / 2) space else end
        return text.take(at).trimEnd() to cut(text.drop(at).trimStart(), max)
    }

    /** Lyric files often open a quote on one line and close it on another. */
    fun lyric(text: String): String = text.replace(Regex("[\"“”„«»]"), "").trim()
}
