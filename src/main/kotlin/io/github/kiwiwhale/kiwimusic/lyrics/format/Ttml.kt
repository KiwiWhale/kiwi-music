package io.github.kiwiwhale.kiwimusic.lyrics.format

import io.github.kiwiwhale.kiwimusic.lyrics.LyricLine

import org.w3c.dom.Element
import javax.xml.parsers.DocumentBuilderFactory

/** Line timing from TTML, as Unison serves it. Word timing is folded into its line. */
object Ttml {
    fun parse(xml: String): List<LyricLine> {
        val factory = DocumentBuilderFactory.newInstance()
        // The text comes from strangers: no DTDs, so no external entities.
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
        val document = factory.newDocumentBuilder().parse(xml.byteInputStream())
        val paragraphs = document.getElementsByTagName("p")
        return (0 until paragraphs.length).mapNotNull { index ->
            val p = paragraphs.item(index) as Element
            val time = time(p.getAttribute("begin")) ?: return@mapNotNull null
            LyricLine(time, p.textContent.replace(Regex("\\s+"), " ").trim())
        }.sortedBy { it.timeMs }
    }

    /** "12.5s", "01:02.300" or "1:02:03.000". */
    fun time(value: String): Long? {
        val parts = value.removeSuffix("s").split(':').map { it.toDoubleOrNull() ?: return null }
        return Math.round(parts.fold(0.0) { total, part -> total * 60 + part } * 1000)
    }
}
