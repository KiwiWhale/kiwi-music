package io.github.kiwiwhale.kiwimusic.player

import io.github.kiwiwhale.kiwimusic.panel.PlayerPanel
import io.github.kiwiwhale.kiwi.annotation.Component
import io.github.kiwiwhale.kiwi.discord.music.LoopMode
import io.github.kiwiwhale.kiwi.lavalink.model.LavalinkTrack
import io.github.kiwiwhale.kiwimusic.lyrics.LyricsService
import io.github.kiwiwhale.kiwimusic.lyrics.SongQuery
import io.github.kiwiwhale.kiwimusic.lyrics.format.TitleCleaner
import io.github.kiwiwhale.kiwimusic.panel.PanelPublisher
import io.github.kiwiwhale.kiwimusic.util.Artwork
import io.github.kiwiwhale.kiwimusic.util.EndWatch
import io.github.kiwiwhale.kiwimusic.util.Songs
import kotlinx.coroutines.*

/** Discord still has to hand the new picture to the listener after our edit returns. */
private const val VIEWER_DELAY_MS = 500L

/** While a song plays: looks up its lyrics and keeps the panel in step. */
@Component
class TrackFollower(
    private val lyricsService: LyricsService,
    private val panels: PanelPublisher,
    private val voice: VoiceAccess,
) {
    /** Runs until cancelled. Returns normally only when the bot was removed from voice. */
    suspend fun follow(session: Session, track: LavalinkTrack): Unit = coroutineScope {
        val search = launch { findLyrics(session, track) }
        session.cover = null
        val cover = launch { session.cover = Artwork.load(Artwork.large(track)) }
        var shownLine = Int.MIN_VALUE
        var shownState = ""
        var shownAt = 0L
        var joined = false
        val end = EndWatch()
        // How long an edit has been taking, drawing and upload included.
        var editMs = 700L
        // Read the position all the time: an upload would otherwise leave the clock behind the song.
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
            if (end.isOver(System.currentTimeMillis(), player.position.inWholeMilliseconds, Songs.length(track), player.isPaused)) {
                advance(session, track)
                awaitCancellation()
            }
            // Draw what will be sung when the picture arrives, not what is sung now.
            val lead = if (player.isPaused) 0 else (editMs + VIEWER_DELAY_MS).coerceAtMost(2_500)
            val position = session.position() + lead
            val sungAt = position + session.offsetMs
            val lyrics = session.lyrics?.takeIf { it.synced }
            val line = lyrics?.lineAt(sungAt) ?: -1
            val untilNext = lyrics?.lines?.getOrNull(line + 1)?.let { it.timeMs - sungAt }
            val state = "${session.cover?.hashCode()}|${player.isPaused}|${player.loop}|${player.volume}|${session.searching}|${player.upcoming.size}"
            val now = System.currentTimeMillis()
            // A progress-only edit must not be in the way when the next line is due.
            val tick = !player.isPaused && now - shownAt >= 5_000 && (untilNext == null || untilNext > 2_000)
            val due = line != shownLine || state != shownState || tick
            // Never faster than Discord's rate limit likes.
            if (due && now - shownAt >= 1_100) {
                panels.show(session.guildId, session.textChannelId, PlayerPanel.view(session, track, position, line))
                editMs = (editMs * 3 + (System.currentTimeMillis() - now)) / 4
                shownLine = line
                shownState = state
                shownAt = now
            }
            delay(100)
        }
        clock.cancel()
        search.cancel()
        cover.cancel()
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
        if (!track.isStream) session.lyrics = lyricsService.find(query(track))
        session.searching = false
        // Look up the next song ahead of time; the answer is remembered.
        session.player.upcoming.firstOrNull()?.takeIf { !it.isStream }?.let { lyricsService.find(query(it)) }
    }

    private fun query(track: LavalinkTrack): SongQuery {
        val (title, artist) = TitleCleaner.clean(track.title, track.author)
        val videoId = track.uri?.takeIf { track.source == "youtube" }
            ?.substringAfter("v=", "")?.substringBefore('&')?.ifEmpty { null }
        return SongQuery(title, artist, (Songs.length(track) ?: 0) / 1000, videoId,
            TitleCleaner.artistNames(track.title, track.author))
    }
}
