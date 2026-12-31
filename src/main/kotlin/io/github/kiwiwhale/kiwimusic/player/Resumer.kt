package io.github.kiwiwhale.kiwimusic.player

import io.github.kiwiwhale.kiwi.annotation.Component
import io.github.kiwiwhale.kiwi.annotation.OnStart
import io.github.kiwiwhale.kiwi.annotation.OnStop
import io.github.kiwiwhale.kiwi.discord.annotation.Subscribe
import io.github.kiwiwhale.kiwi.discord.event.GuildAvailable
import io.github.kiwiwhale.kiwi.discord.music.LoopMode
import io.github.kiwiwhale.kiwi.lavalink.Lavalink
import io.github.kiwiwhale.kiwi.lavalink.model.LavalinkTrack
import io.github.kiwiwhale.kiwimusic.util.quietly
import kotlinx.coroutines.*
import java.util.concurrent.ConcurrentHashMap
import kotlin.time.Duration.Companion.milliseconds

private const val SAVE_EVERY = 10_000L
private const val TOO_OLD = 30 * 60_000L
private const val RESTORE_LIMIT = 100

/** Writes down what is playing, and starts it again after a restart. */
@Component
class Resumer(
    private val store: PlaybackStore,
    private val players: PlayerManager,
    private val voice: VoiceAccess,
    private val lavalink: Lavalink,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    // A server becomes available again after every reconnect; restore only once.
    private val seen = ConcurrentHashMap.newKeySet<String>()

    @OnStart
    fun start() {
        scope.launch {
            while (isActive) {
                delay(SAVE_EVERY)
                quietly { saveAll() }
            }
        }
    }

    @OnStop
    fun stop() {
        try {
            saveAll()
        } finally {
            store.closing = true
            scope.cancel()
        }
    }

    @Subscribe
    fun onGuildAvailable(event: GuildAvailable) {
        if (!seen.add(event.id)) return
        val snapshot = store.snapshot(event.id) ?: return
        if (System.currentTimeMillis() - snapshot.savedAt > TOO_OLD) return store.forget(event.id)
        scope.launch { quietly { restore(event.id, snapshot) } }
    }

    private fun saveAll() {
        players.all().forEach { session ->
            val player = session.player
            val current = player.current ?: return@forEach
            val channel = voice.botChannel(session.guildId) ?: return@forEach
            val tracks = (listOf(current) + player.upcoming).take(RESTORE_LIMIT).mapNotNull { track ->
                track.uri?.let { SavedTrack(it, session.requesters[track.encoded]) }
            }
            if (current.uri == null) return@forEach
            store.save(session.guildId, Snapshot(
                channel, session.textChannelId, session.position(), player.isPaused,
                player.volume, player.loop.name, System.currentTimeMillis(), tracks,
            ))
        }
    }

    private suspend fun restore(guildId: String, snapshot: Snapshot) {
        // Voice states arrive with the server; Lavalink may still be starting.
        delay(3_000)
        if (players.session(guildId) != null) return
        if (!voice.hasListeners(snapshot.voiceChannelId) || snapshot.tracks.isEmpty()) return store.forget(guildId)
        val saved = snapshot.tracks.first()
        var first: LavalinkTrack? = null
        for (attempt in 1..5) {
            first = load(saved.uri)
            if (first != null) break
            delay(5_000)
        }
        val track = first ?: return store.forget(guildId)

        // After a crash Discord may still show us in voice, and joining again would carry no sound.
        if (voice.botChannel(guildId) != null) {
            lavalink.leave(guildId)
            delay(1_500)
        }
        if (players.session(guildId) != null) return
        val player = lavalink.join(guildId, snapshot.voiceChannelId)
        val session = players.open(player, snapshot.textChannelId)
        player.setVolume(snapshot.volume.coerceIn(0, 150))
        player.loop = LoopMode.entries.firstOrNull { it.name == snapshot.loop } ?: LoopMode.OFF
        saved.requester?.let { session.requesters[track.encoded] = it }
        player.play(track)
        if (!track.isStream && snapshot.positionMs > 0) {
            player.seek(snapshot.positionMs.milliseconds)
            session.jump(snapshot.positionMs)
        }
        if (snapshot.paused) player.pause()
        println("[이어 재생] ${track.title}")

        for (next in snapshot.tracks.drop(1)) {
            // Stopped or left while the rest was loading.
            if (players.session(guildId) !== session || player.current == null) return
            val loaded = load(next.uri) ?: continue
            next.requester?.let { session.requesters[loaded.encoded] = it }
            player.play(loaded)
        }
    }

    private suspend fun load(uri: String): LavalinkTrack? = try {
        lavalink.load(uri).first
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        System.err.println("Resume failed: ${e.message}")
        null
    }
}
