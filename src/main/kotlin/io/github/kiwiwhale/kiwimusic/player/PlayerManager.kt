package io.github.kiwiwhale.kiwimusic.player

import io.github.kiwiwhale.kiwi.annotation.Component
import io.github.kiwiwhale.kiwi.discord.client.DiscordClient
import io.github.kiwiwhale.kiwi.discord.message.Markdown
import io.github.kiwiwhale.kiwi.discord.music.PlayerEvent
import io.github.kiwiwhale.kiwi.lavalink.Lavalink
import io.github.kiwiwhale.kiwi.lavalink.model.LavalinkTrack
import io.github.kiwiwhale.kiwi.lavalink.player.LavalinkPlayer
import io.github.kiwiwhale.kiwimusic.panel.PanelPublisher
import io.github.kiwiwhale.kiwimusic.util.quietly
import kotlinx.coroutines.*
import java.util.concurrent.ConcurrentHashMap

/** Creates and ends sessions, and reacts to what their players do. */
@Component
class PlayerManager(
    private val lavalink: Lavalink,
    private val client: DiscordClient,
    private val panels: PanelPublisher,
    private val follower: TrackFollower,
    private val store: PlaybackStore,
    private val recommender: Recommender,
    private val voice: VoiceAccess,
) {
    private val sessions = ConcurrentHashMap<String, Session>()

    /** Outlives sessions, so ending one from inside itself is safe. */
    private val background = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    fun session(guildId: String): Session? = sessions[guildId]

    fun all(): Collection<Session> = sessions.values

    /** Servers where a song is playing, not paused. */
    fun playingCount(): Int = sessions.values.count { it.track != null && !it.player.isPaused }

    @Synchronized
    fun open(player: LavalinkPlayer, textChannelId: String): Session {
        sessions[player.guildId]?.let {
            // Lavalink makes a new player after a disconnect; follow the new one.
            if (it.player === player) return it.also { s -> s.textChannelId = textChannelId }
            it.scope.cancel()
        }
        val session = Session(player, textChannelId)
        sessions[player.guildId] = session
        // Undispatched: listening starts before the first track does.
        session.scope.launch(start = CoroutineStart.UNDISPATCHED) {
            player.events.collect { event -> onEvent(session, event) }
        }
        return session
    }

    suspend fun leave(guildId: String) {
        // Shutting down: what is playing is kept for the next start.
        if (store.closing) return
        store.forget(guildId)
        sessions.remove(guildId)?.let {
            it.trackJob?.cancelAndJoin()
            it.scope.cancel()
        }
        panels.clear(guildId)
        lavalink.leave(guildId)
    }

    private suspend fun onEvent(session: Session, event: PlayerEvent<LavalinkTrack>) {
        when (event) {
            is PlayerEvent.Started -> start(session, event.track)
            is PlayerEvent.Ended -> session.failures = 0
            is PlayerEvent.Failed -> quietly { recover(session, event) }
            PlayerEvent.QueueEnded -> finish(session)
        }
    }

    private suspend fun start(session: Session, track: LavalinkTrack) {
        session.idleJob?.cancel()
        session.trackJob?.cancelAndJoin()
        session.track = track
        session.lyrics = null
        session.silent = emptyList()
        session.jump(0)
        session.searching = true
        session.offsetMs = store.offset(session.guildId, track)
        session.stoppedByUser = false
        session.remember(track.uri, recommender.key(track))
        session.trackJob = session.scope.launch {
            follower.follow(session, track)
            background.launch { leave(session.guildId) }
        }
    }

    /** Tries the song from another source once before giving up on it. */
    private suspend fun recover(session: Session, event: PlayerEvent.Failed<LavalinkTrack>) {
        val broken = event.track
        session.failures++
        val other = if (session.retried.add(recommender.key(broken))) recommender.replacement(broken) else null
        if (other == null || sessions[session.guildId] !== session) {
            client.send(session.textChannelId, "**${Markdown.escape(broken.title)}** 재생 실패: ${event.message}")
            return
        }
        session.requesters[broken.encoded]?.let { session.requesters[other.encoded] = it }
        val player = session.player
        player.play(other)
        // Next in line, if something else has started meanwhile.
        if (player.upcoming.size > 1 && player.upcoming.last().encoded == other.encoded) {
            player.move(player.upcoming.lastIndex, 0)
        }
    }

    private suspend fun finish(session: Session) {
        // A replacement or a new request got in before we heard the queue had ended.
        if (session.player.current != null) return
        session.trackJob?.cancelAndJoin()
        val last = session.track
        if (last != null && autoplay(session, last)) return
        store.forget(session.guildId)
        session.track = null
        panels.clear(session.guildId)
        session.idleJob = session.scope.launch {
            delay(5 * 60_000)
            background.launch { leave(session.guildId) }
        }
    }

    private suspend fun autoplay(session: Session, last: LavalinkTrack): Boolean {
        val guildId = session.guildId
        // Not after "stop", and not round and round when nothing will play.
        if (session.stoppedByUser || session.failures >= 3 || !store.autoplay(guildId)) return false
        val channel = voice.botChannel(guildId) ?: return false
        if (!voice.hasListeners(channel)) return false
        val next = recommender.next(last, session.played()) ?: return false
        if (sessions[guildId] !== session || session.stoppedByUser) return false
        if (session.player.current == null) session.player.play(next)
        return true
    }
}
