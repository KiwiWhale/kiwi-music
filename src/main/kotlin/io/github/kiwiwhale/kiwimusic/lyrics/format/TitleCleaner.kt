package io.github.kiwiwhale.kiwimusic.lyrics.format

/** Turns video titles such as "IU(아이유) _ Love wins all [MV]" into something lyric sites know. */
object TitleCleaner {
    private val noise =
        """(official|music\s*video|\bm/?v\b|audio|lyrics?|visualizer|뮤직\s*비디오|공식|가사|\b4k\b|\bhd\b)"""
    private val bracketed = Regex("""[\(\[【][^\)\]】]*$noise[^\)\]】]*[\)\]】]""", RegexOption.IGNORE_CASE)
    private val trailing = Regex("""\s+(official\s+)?(music\s+video|m/?v)\s*$""", RegexOption.IGNORE_CASE)
    private val separator = Regex("""\s+[-–—_|]\s+""")

    // "정리ㅣLyrics/가사": a tail behind a bar that only describes the video.
    private val barTail = Regex("""\s*[ㅣ｜│|][^ㅣ｜│|]*$noise[^ㅣ｜│|]*$""", RegexOption.IGNORE_CASE)
    private val wordTail = Regex("""\s+(가사|lyrics)(\s*/\s*(가사|lyrics))?\s*$""", RegexOption.IGNORE_CASE)

    // 범진 '인사'
    private val quoted = Regex("""^(.+?)\s+['‘]([^'‘’]*[가-힣][^'‘’]*)['’](\s.*)?$""")

    fun clean(title: String, author: String): Pair<String, String> {
        val (name, artist) = split(title, author)
        return name to withoutAlias(artist)
    }

    /** Every name the artist goes by here: "태리(Terry)" gives 태리 and Terry. */
    fun artistNames(title: String, author: String): List<String> {
        val raw = split(title, author).second
        val inside = Regex("""\(([^)]+)\)""").findAll(raw).map { it.groupValues[1].trim() }
        return (listOf(withoutAlias(raw)) + inside).filter { it.isNotBlank() }.distinct()
    }

    /** Title, and the artist as written. */
    private fun split(title: String, author: String): Pair<String, String> {
        val artist = author.removeSuffix(" - Topic").removeSuffix("VEVO")
        val bare = title.replace(bracketed, "").replace(barTail, "").replace(trailing, "").replace(wordTail, "")
            .trim().ifEmpty { title }
        if (author.endsWith(" - Topic")) return bare to artist
        // "Artist - Title" is the usual shape of an upload's title.
        val parts = bare.split(separator, limit = 2)
        if (parts.size == 2) return parts[1].trim() to parts[0]
        val match = quoted.find(bare) ?: return bare to artist
        return match.groupValues[2].trim() to match.groupValues[1]
    }

    /** "IU(아이유)" is searched as "IU". */
    private fun withoutAlias(name: String) = name.replace(Regex("""\s*\([^)]*\)"""), "").trim().ifEmpty { name.trim() }

    fun key(text: String): String =
        text.lowercase().replace(Regex("""[\(\[][^\)\]]*[\)\]]"""), "").filter { it.isLetterOrDigit() }
}
