package io.github.kiwiwhale.kiwimusic.panel

import io.github.kiwiwhale.kiwi.discord.message.ButtonStyle
import io.github.kiwiwhale.kiwi.discord.message.ContainerBuilder
import io.github.kiwiwhale.kiwi.discord.message.OutgoingMessage
import io.github.kiwiwhale.kiwi.discord.message.message
import io.github.kiwiwhale.kiwi.lavalink.model.LavalinkTrack
import io.github.kiwiwhale.kiwimusic.player.Session
import io.github.kiwiwhale.kiwimusic.util.Fit
import io.github.kiwiwhale.kiwimusic.util.SongClock
import io.github.kiwiwhale.kiwimusic.util.TimeFormat
import io.github.kiwiwhale.kiwimusic.util.Songs
import io.github.kiwiwhale.kiwimusic.util.loopName

/** The panel while a song plays: plain text, so it can change quickly. */
object PlayerPanel {
    /** The lyric line being sung when the video is at [position], or -1. */
    fun lineAt(session: Session, position: Long): Int {
        val lyrics = session.lyrics?.takeIf { it.synced } ?: return -1
        return lyrics.lineAt(SongClock.songTime(position, session.silent) + session.offsetMs)
    }

    fun view(session: Session, track: LavalinkTrack, position: Long, line: Int): OutgoingMessage = message {
        container(accent = if (session.player.isPaused) Theme.PAUSED else Theme.GREEN) {
            val name = Songs.plain(Fit.cut(Songs.title(track), 24))
            val title = track.uri?.let { "[$name](<$it>)" } ?: name
            // Four lines beside the cover, so that it has no empty space under the text.
            val artist = Songs.plain(Fit.cut(Songs.artist(track), 34))
            val who = session.requesters[track.encoded]?.let { "<@$it>" } ?: "자동 재생"
            val header = "### $title\n$artist\n-# $who · 볼륨 ${session.player.volume}%\n-# ${progress(session, track, position)}"
            val art = track.artworkUrl
            if (art != null) section(header, thumbnail = art) else text(header)
            separator()
            text(lyricRows(session, line))
            separator()
            controls(session)
            details(session)?.let { text(it) }
        }
    }

    /** The line before, the line being sung, the line after. Empty ones are left out, so there are no holes. */
    private fun lyricRows(session: Session, line: Int): String {
        val lyrics = session.lyrics
        val synced = lyrics?.synced == true
        fun sung(i: Int) = if (synced) Fit.lyric(lyrics?.lines?.getOrNull(i)?.text.orEmpty()) else ""
        // Discord wraps a long line by itself, so nothing is cut off.
        fun small(i: Int) = Songs.plain(sung(i)).ifEmpty { null }?.let { "-# $it" }
        val now = when {
            session.searching -> "가사를 찾는 중이에요"
            lyrics == null -> "이 곡은 가사가 없어요"
            !synced -> "가사 버튼으로 전체를 볼 수 있어요"
            else -> sung(line).ifEmpty { "♪" }
        }
        return listOfNotNull(small(line - 1), "### ${Songs.plain(now)}", small(line + 1)).joinToString("\n")
    }

    private fun progress(session: Session, track: LavalinkTrack, position: Long): String {
        val paused = if (session.player.isPaused) " · 일시정지" else ""
        val length = Songs.length(track) ?: return (if (track.isStream) "LIVE" else TimeFormat.time(position)) + paused
        val at = position.coerceIn(0, length)
        return "${TimeFormat.time(at)}  ${TimeFormat.bar(at, length, 13)}  ${TimeFormat.time(length)}$paused"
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

    private fun details(session: Session): String? {
        val facts = listOfNotNull(
            loopName(session.player.loop.name).takeIf { it != "반복 끔" },
            session.player.upcoming.size.takeIf { it > 0 }?.let { "대기 ${it}곡" },
        )
        return if (facts.isEmpty()) null else "-# ${facts.joinToString(" · ")}"
    }
}
