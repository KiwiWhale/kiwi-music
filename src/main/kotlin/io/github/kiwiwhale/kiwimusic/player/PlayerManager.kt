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
) {
    private val sessions = ConcurrentHashMap<String, Session>()

    /** Outlives sessions, so ending one from inside itself is safe. */
    private val background = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    fun session(guildId: String): Session? = sessions[guildId]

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
            is PlayerEvent.Ended -> {}
            is PlayerEvent.Failed -> quietly {
                client.send(session.textChannelId, "**${Markdown.escape(event.track.title)}** 재생 실패: ${event.message}")
            }
            PlayerEvent.QueueEnded -> finish(session)
        }
    }

    private suspend fun start(session: Session, track: LavalinkTrack) {
        session.idleJob?.cancel()
        session.trackJob?.cancelAndJoin()
        session.track = track
        session.lyrics = null
        session.searching = true
        session.offsetMs = 0
        session.trackJob = session.scope.launch {
            follower.follow(session, track)
            background.launch { leave(session.guildId) }
        }
    }

    private suspend fun finish(session: Session) {
        session.trackJob?.cancelAndJoin()
        session.track = null
        panels.clear(session.guildId)
        session.idleJob = session.scope.launch {
            delay(5 * 60_000)
            background.launch { leave(session.guildId) }
        }
    }
}
