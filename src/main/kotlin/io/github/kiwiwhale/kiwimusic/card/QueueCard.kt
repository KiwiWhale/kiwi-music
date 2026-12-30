package io.github.kiwiwhale.kiwimusic.card

import io.github.kiwiwhale.kiwi.discord.message.ButtonStyle
import io.github.kiwiwhale.kiwi.discord.message.MessageBuilder
import io.github.kiwiwhale.kiwi.lavalink.model.LavalinkTrack
import io.github.kiwiwhale.kiwimusic.panel.Theme
import io.github.kiwiwhale.kiwimusic.util.Fit
import io.github.kiwiwhale.kiwimusic.util.Songs
import io.github.kiwiwhale.kiwimusic.util.TimeFormat

private const val PER_PAGE = 10

object QueueCard {
    fun page(current: LavalinkTrack, upcoming: List<LavalinkTrack>, page: Int): MessageBuilder.() -> Unit {
        val pages = maxOf(1, (upcoming.size + PER_PAGE - 1) / PER_PAGE)
        val at = page.coerceIn(0, pages - 1)
        val rows = upcoming.drop(at * PER_PAGE).take(PER_PAGE).mapIndexed { i, track ->
            "`${(at * PER_PAGE + i + 1).toString().padStart(2, '0')}` **${title(track)}** · ${artist(track)} · ${length(track)}"
        }
        val total = upcoming.sumOf { Songs.length(it) ?: 0 }
        return {
            ephemeral = true
            container(accent = Theme.GREEN) {
                val now = "-# 지금 재생 중\n### ${title(current)}\n${artist(current)} · ${length(current)}"
                val art = current.artworkUrl
                if (art != null) section(now, thumbnail = art) else text(now)
                separator()
                text(if (rows.isEmpty()) "-# 다음 곡이 없어요. `/play`로 추가해 보세요." else rows.joinToString("\n"))
                separator()
                text("-# 대기열 ${upcoming.size}곡 · 총 ${TimeFormat.time(total)} · ${at + 1}/$pages 페이지")
                if (pages > 1) row {
                    button("music:queue:${at - 1}", "이전 페이지", ButtonStyle.SECONDARY, disabled = at == 0)
                    button("music:queue:${at + 1}", "다음 페이지", ButtonStyle.SECONDARY, disabled = at == pages - 1)
                }
            }
        }
    }

    private fun title(track: LavalinkTrack) = Songs.plain(Fit.cut(Songs.title(track), 28))

    private fun artist(track: LavalinkTrack) = Songs.plain(Fit.cut(Songs.artist(track), 18))

    private fun length(track: LavalinkTrack) =
        if (track.isStream) "LIVE" else Songs.length(track)?.let(TimeFormat::time) ?: "-:--"
}
