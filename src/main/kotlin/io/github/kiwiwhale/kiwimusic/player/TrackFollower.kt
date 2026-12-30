package io.github.kiwiwhale.kiwimusic.player

import io.github.kiwiwhale.kiwi.annotation.Component
import io.github.kiwiwhale.kiwi.discord.music.LoopMode
import io.github.kiwiwhale.kiwi.lavalink.model.LavalinkTrack
import io.github.kiwiwhale.kiwimusic.lyrics.LyricsService
import io.github.kiwiwhale.kiwimusic.lyrics.SongQuery
import io.github.kiwiwhale.kiwimusic.lyrics.format.TitleCleaner
import io.github.kiwiwhale.kiwimusic.panel.PanelPublisher
import io.github.kiwiwhale.kiwimusic.panel.PlayerPanel
import io.github.kiwiwhale.kiwimusic.util.Artwork
import io.github.kiwiwhale.kiwimusic.util.EndWatch
import io.github.kiwiwhale.kiwimusic.util.Songs
import kotlinx.coroutines.*
import kotlin.time.Duration.Companion.milliseconds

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
        while (isActive) {
            val inChannel = voice.botChannel(session.guildId) != null
            if (joined && !inChannel) break
            joined = joined || inChannel

            val player = session.player
            if (end.isOver(System.currentTimeMillis(), player.position.inWholeMilliseconds, Songs.length(track), player.isPaused)) {
                advance(session, track)
                awaitCancellation()
            }
            val position = session.position()
            val line = session.lyrics?.takeIf { it.synced }?.lineAt(position + session.offsetMs) ?: -1
            val state = "${session.cover?.hashCode()}|${player.isPaused}|${player.loop}|${player.volume}|${session.searching}|${player.upcoming.size}"
            val now = System.currentTimeMillis()
            // Edit on change only, and never faster than Discord's rate limit likes.
            val due = line != shownLine || state != shownState || (!player.isPaused && now - shownAt >= 5_000)
            if (due && now - shownAt >= 1_500) {
                panels.show(session.guildId, session.textChannelId, PlayerPanel.view(session, track, position, line))
                shownLine = line
                shownState = state
                shownAt = now
            }
            delay(250.milliseconds)
        }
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
        if (!track.isStream) {
            val [title, artist] = TitleCleaner.clean(track.title, track.author)
            val videoId = track.uri?.takeIf { track.source == "youtube" }
                ?.substringAfter("v=", "")?.substringBefore('&')?.ifEmpty { null }
            session.lyrics = lyricsService.find(SongQuery(title, artist, (Songs.length(track) ?: 0) / 1000, videoId,
                TitleCleaner.artistNames(track.title, track.author)))
        }
        session.searching = false
    }
}
