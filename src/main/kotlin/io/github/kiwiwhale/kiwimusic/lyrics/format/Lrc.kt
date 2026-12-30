package io.github.kiwiwhale.kiwimusic.lyrics.format

import io.github.kiwiwhale.kiwimusic.lyrics.LyricLine

object Lrc {
    private val stamp = Regex("""\[(\d{1,3}):(\d{2})(?:[.:](\d{1,3}))?]""")
    private val wordStamp = Regex("""<\d{1,3}:\d{2}(?:[.:]\d{1,3})?>""")
    private val offset = Regex("""^\[offset:\s*([+-]?\d+)]""", RegexOption.IGNORE_CASE)

    fun parse(text: String): List<LyricLine> {
        var shift = 0L
        val lines = mutableListOf<LyricLine>()
        for (raw in text.lines()) {
            val row = raw.trim()
            val header = offset.find(row)
            if (header != null) {
                shift = header.groupValues[1].toLong()
                continue
            }
            // Several stamps may share one line: [00:10.00][00:40.00]chorus
            val stamps = mutableListOf<MatchResult>()
            var at = 0
            while (true) {
                val match = stamp.find(row, at)?.takeIf { it.range.first == at } ?: break
                stamps += match
                at = match.range.last + 1
            }
            val words = row.substring(at).replace(wordStamp, "").trim()
            for (match in stamps) {
                val (min, sec, fraction) = match.destructured
                val ms = if (fraction.isEmpty()) 0L else fraction.padEnd(3, '0').toLong()
                lines += LyricLine(min.toLong() * 60_000 + sec.toLong() * 1000 + ms, words)
            }
        }
        return lines.map { it.copy(timeMs = (it.timeMs - shift).coerceAtLeast(0)) }.sortedBy { it.timeMs }
    }
}

