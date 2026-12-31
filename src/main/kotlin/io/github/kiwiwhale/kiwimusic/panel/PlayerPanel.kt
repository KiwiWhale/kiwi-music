package io.github.kiwiwhale.kiwimusic.panel

import io.github.kiwiwhale.kiwi.discord.message.ButtonStyle
import io.github.kiwiwhale.kiwi.discord.message.ContainerBuilder
import io.github.kiwiwhale.kiwi.discord.message.OutgoingMessage
import io.github.kiwiwhale.kiwi.discord.message.message
import io.github.kiwiwhale.kiwi.lavalink.model.LavalinkTrack
import io.github.kiwiwhale.kiwimusic.player.Session
import io.github.kiwiwhale.kiwimusic.util.Fit
import io.github.kiwiwhale.kiwimusic.util.Songs
import io.github.kiwiwhale.kiwimusic.util.loopName

/** The panel while a song plays: one picture, the buttons, a line of details. */
object PlayerPanel {
    fun view(session: Session, track: LavalinkTrack, position: Long, line: Int): OutgoingMessage = message {
        file("player.png", PlayerImage.png(frame(session, track, position, line)))
        // A container is the only box that lets the picture use the full width.
        container(accent = if (session.player.isPaused) Theme.PAUSED else Theme.GREEN) {
            gallery("attachment://player.png")
            controls(session)
            text(details(session, track))
        }
    }

    fun frame(session: Session, track: LavalinkTrack, position: Long, line: Int): PlayerFrame {
        val lyrics = session.lyrics
        fun sung(i: Int) = Fit.lyric(lyrics?.lines?.getOrNull(i)?.text.orEmpty())
        val synced = lyrics?.synced == true
        val now = when {
            session.searching -> "가사를 찾는 중이에요"
            lyrics == null -> "이 곡은 가사가 없어요"
            !synced -> "가사 버튼으로 전체를 볼 수 있어요"
            else -> sung(line).ifEmpty { "♪" }
        }
        return PlayerFrame(
            title = Songs.title(track),
            artist = Songs.artist(track),
            cover = session.cover,
            position = position,
            length = Songs.length(track),
            before = if (synced) sung(line - 1) else "",
            now = now,
            after = if (synced) sung(line + 1) else "",
            paused = session.player.isPaused,
            live = track.isStream,
        )
    }

    /**
     * Two rows of five. Icons and two-letter words both get Discord's smallest button,
     * so the columns line up.
     */
    private fun ContainerBuilder.controls(session: Session) {
        val player = session.player
        val looping = loopName(player.loop.name) != "반복 끔"
        row {
            fun icon(id: String, name: String, word: String, style: ButtonStyle = ButtonStyle.SECONDARY) {
                val emoji = Icons.of(name)
                button(id, if (emoji == null) word else "", style, emoji = emoji)
            }
            icon("music:loop", if (player.loop.name == "TRACK") "loop_one" else "loop", "반복",
                if (looping) ButtonStyle.SUCCESS else ButtonStyle.SECONDARY)
            icon("music:restart", "prev", "처음")
            if (player.isPaused) icon("music:pause", "play", "재생", ButtonStyle.PRIMARY)
            else icon("music:pause", "pause", "일시정지", ButtonStyle.PRIMARY)
            icon("music:skip", "next", "다음")
            icon("music:shuffle", "shuffle", "셔플")
        }
        row {
            button("music:add", "추가", ButtonStyle.SUCCESS)
            button("music:queue:0", "대기열", ButtonStyle.SECONDARY)
            button("music:lyrics:0", "가사", ButtonStyle.SECONDARY)
            button("music:volume", "볼륨", ButtonStyle.SECONDARY)
            button("music:stop", "정지", ButtonStyle.DANGER)
        }
    }

    private fun details(session: Session, track: LavalinkTrack): String {
        val facts = listOfNotNull(
            session.requesters[track.encoded]?.let { "신청자 <@$it>" } ?: "자동 재생",
            "볼륨 ${session.player.volume}%",
            loopName(session.player.loop.name).takeIf { it != "반복 끔" },
            session.player.upcoming.size.takeIf { it > 0 }?.let { "대기 ${it}곡" },
            track.uri?.let { "[원본 링크](<$it>)" },
        ).joinToString(" · ")
        val source = session.lyrics?.let { "\n-# 가사 ${it.source}" + it.credit?.let { c -> " · $c" }.orEmpty() }
        return "-# $facts${source.orEmpty()}"
    }
}
