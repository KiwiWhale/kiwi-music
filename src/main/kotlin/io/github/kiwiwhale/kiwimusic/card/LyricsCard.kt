package io.github.kiwiwhale.kiwimusic.card

import io.github.kiwiwhale.kiwi.discord.message.ButtonStyle
import io.github.kiwiwhale.kiwi.discord.message.MessageBuilder
import io.github.kiwiwhale.kiwi.lavalink.model.LavalinkTrack
import io.github.kiwiwhale.kiwimusic.lyrics.Lyrics
import io.github.kiwiwhale.kiwimusic.panel.Theme
import io.github.kiwiwhale.kiwimusic.util.Fit
import io.github.kiwiwhale.kiwimusic.util.Songs

private const val PER_PAGE = 24

object LyricsCard {
    fun page(track: LavalinkTrack, lyrics: Lyrics, page: Int): MessageBuilder.() -> Unit {
        val chunks = lyrics.plain.lines().map(Fit::lyric).chunked(PER_PAGE)
        val at = page.coerceIn(0, chunks.lastIndex)
        return {
            ephemeral = true
            container(accent = Theme.GREEN) {
                val head = "-# 전체 가사\n### ${Songs.plain(Songs.title(track))}\n${Songs.plain(Songs.artist(track))}"
                val art = track.artworkUrl
                if (art != null) section(head, thumbnail = art) else text(head)
                separator()
                text(Songs.plain(chunks[at].joinToString("\n")).take(3000).ifBlank { "♪" })
                separator()
                val credit = lyrics.credit?.let { "\n-# $it" }.orEmpty()
                text("-# 가사 제공 ${lyrics.source} · ${at + 1}/${chunks.size} 페이지$credit")
                if (chunks.size > 1) row {
                    button("music:lyrics:${at - 1}", "이전 페이지", ButtonStyle.SECONDARY, disabled = at == 0)
                    button("music:lyrics:${at + 1}", "다음 페이지", ButtonStyle.SECONDARY, disabled = at == chunks.lastIndex)
                }
            }
        }
    }
}
