package io.github.kiwiwhale.kiwimusic

import io.github.kiwiwhale.kiwi.check.annotation.Test
import io.github.kiwiwhale.kiwi.check.assertEquals
import io.github.kiwiwhale.kiwimusic.lyrics.format.Lrc
import io.github.kiwiwhale.kiwimusic.lyrics.format.TitleCleaner
import io.github.kiwiwhale.kiwimusic.util.LinkPolicy

class LogicTest {
    @Test
    fun `reads repeated time stamps`() {
        assertEquals(listOf(1_000L, 2_500L), Lrc.parse("[00:02.50][00:01.00]la").map { it.timeMs })
    }

    @Test
    fun `cleans a video title`() {
        assertEquals("Love wins all" to "IU", TitleCleaner.clean("IU - Love wins all [Official MV]", "1theK"))
    }

    @Test
    fun `refuses other links`() {
        assertEquals(null, LinkPolicy.identifier("http://169.254.169.254/"))
    }

    @Test
    fun `shows the song instead of the video title`() {
        assertEquals("Shape of You" to "Ed Sheeran", TitleCleaner.clean("Ed Sheeran - Shape of You (Lyrics)", "7clouds"))
    }
}
