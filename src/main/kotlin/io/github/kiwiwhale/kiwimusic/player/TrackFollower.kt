package io.github.kiwiwhale.kiwimusic.player

import io.github.kiwiwhale.kiwimusic.panel.PlayerPanel
import io.github.kiwiwhale.kiwi.annotation.Component
import io.github.kiwiwhale.kiwi.discord.music.LoopMode
import io.github.kiwiwhale.kiwi.lavalink.model.LavalinkTrack
import io.github.kiwiwhale.kiwimusic.lyrics.LyricsService
import io.github.kiwiwhale.kiwimusic.lyrics.NonMusic
import io.github.kiwiwhale.kiwimusic.lyrics.SongQuery
import io.github.kiwiwhale.kiwimusic.lyrics.format.TitleCleaner
import io.github.kiwiwhale.kiwimusic.panel.PanelPublisher
import io.github.kiwiwhale.kiwimusic.util.EndWatch
import io.github.kiwiwhale.kiwimusic.util.SongClock
import io.github.kiwiwhale.kiwimusic.util.Songs
import kotlinx.coroutines.*

/**
 * How far the words stay behind Lavalink's position. It counts what has been sent, and the
 * listener hears that a moment later; this also outweighs the time an edit takes to arrive.
 */
private const val LYRIC_DELAY_MS = 400L

/** While a song plays: looks up its lyrics and keeps the panel in step. */
@Component
class TrackFollower(
    private val lyricsService: LyricsService,
    private val panels: PanelPublisher,
    private val voice: VoiceAccess,
    private val nonMusic: NonMusic,
) {
    /** Runs until cancelled. Returns normally only when the bot was removed from voice. */
    suspend fun follow(session: Session, track: LavalinkTrack): Unit = coroutineScope {
        val search = launch { findLyrics(session, track) }
        var shownLine = Int.MIN_VALUE
        var shownState = ""
        var shownAt = 0L
        var joined = false
        // Time to leave between edits. It grows when Discord makes us wait.
        var gap = 1_200L
        val end = EndWatch()
        var warned = false
        // Read the position all the time: a slow edit would otherwise leave the clock behind the song.
        val clock = launch {
            while (isActive) {
                session.position()
                delay(50)
            }
        }
        while (isActive) {
            val inChannel = voice.botChannel(session.guildId) != null
            if (joined && !inChannel) break
            joined = joined || inChannel

            val player = session.player
            val reported = player.position.inWholeMilliseconds
            val length = Songs.length(track)
            if (!warned && reported == 0L && session.position() > 8_000) {
                warned = true
                println("[위치] Lavalink의 위치 보고가 없어 자체 시계를 씁니다.")
            }
            // With no reports at all, the clock is the only way to tell that the song is over.
            val overdue = reported == 0L && length != null && session.position() > length + 5_000
            if (overdue || end.isOver(System.currentTimeMillis(), reported, length, player.isPaused)) {
                advance(session, track)
                awaitCancellation()
            }
            val position = session.position()
            val heard = (position - LYRIC_DELAY_MS).coerceAtLeast(0)
            val lyrics = session.lyrics?.takeIf { it.synced }
            val line = PlayerPanel.lineAt(session, heard)
            val sungAt = SongClock.songTime(heard, session.silent) + session.offsetMs
            val untilNext = lyrics?.lines?.getOrNull(line + 1)?.let { it.timeMs - sungAt }
            val state = "${player.isPaused}|${player.loop}|${player.volume}|${session.searching}|${player.upcoming.size}"
            val now = System.currentTimeMillis()
            // A progress-only edit must not be in the way when the next line is due.
            val tick = !player.isPaused && now - shownAt >= 5_000 && (untilNext == null || untilNext > 2_000)
            val due = line != shownLine || state != shownState || tick
            if (due && now - shownAt >= gap) {
                panels.show(session.guildId, session.textChannelId, PlayerPanel.view(session, track, position, line))
                // A slow edit was held back by the rate limit: leave more room.
                gap = if (System.currentTimeMillis() - now < 1_500) (gap - 200).coerceAtLeast(1_200)
                else (gap * 2).coerceAtMost(5_000)
                shownLine = line
                shownState = state
                shownAt = now
            }
            delay(100)
        }
        clock.cancel()
        search.cancel()
    }

    /** Does what the missed end event should have done. */
    private suspend fun advance(session: Session, track: LavalinkTrack) = withContext(NonCancellable) {
        val player = session.player
        if (player.current?.encoded != track.encoded) return@withContext
        val loop = player.loop
        if (loop == LoopMode.TRACK) {
            // A skip never repeats, so put the same song first in line.
            player.loop = LoopMode.OFF
            player.play(track)
            player.move(player.upcoming.lastIndex, 0)
        }
        player.skip()
        player.loop = loop
    }

    private suspend fun findLyrics(session: Session, track: LavalinkTrack) {
        if (!track.isStream) {
            val silent = silentParts(track)
            session.silent = silent
            session.lyrics = lyricsService.find(query(track, silent))
        }
        session.searching = false
        // Look up the next song ahead of time; the answer is remembered.
        session.player.upcoming.firstOrNull()?.takeIf { !it.isStream }?.let { lyricsService.find(query(it, silentParts(it))) }
    }

    private fun videoId(track: LavalinkTrack): String? = track.uri?.takeIf { track.source == "youtube" }
        ?.substringAfter("v=", "")?.substringBefore('&')?.ifEmpty { null }

    private suspend fun silentParts(track: LavalinkTrack): List<LongRange> =
        videoId(track)?.let { nonMusic.find(it) }.orEmpty()

    private fun query(track: LavalinkTrack, silent: List<LongRange>): SongQuery {
        val (title, artist) = TitleCleaner.clean(track.title, track.author)
        // With an intro or a skit, ask for the song's own length, not for timing made for this video.
        val length = ((Songs.length(track) ?: 0) - SongClock.total(silent)).coerceAtLeast(0)
        return SongQuery(title, artist, length / 1000, videoId(track).takeIf { silent.isEmpty() },
            TitleCleaner.artistNames(track.title, track.author))
    }
}
