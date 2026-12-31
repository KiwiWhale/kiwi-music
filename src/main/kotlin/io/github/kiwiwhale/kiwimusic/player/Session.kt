package io.github.kiwiwhale.kiwimusic.player

import io.github.kiwiwhale.kiwi.lavalink.model.LavalinkTrack
import io.github.kiwiwhale.kiwi.lavalink.player.LavalinkPlayer
import io.github.kiwiwhale.kiwimusic.lyrics.Lyrics
import io.github.kiwiwhale.kiwimusic.util.PositionClock
import kotlinx.coroutines.*

/** The state of one server's playback. */
class Session(val player: LavalinkPlayer, @Volatile var textChannelId: String) {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val clock = PositionClock()

    /** Who asked for each queued track, by its encoded form. */
    val requesters = java.util.concurrent.ConcurrentHashMap<String, String>()

    @Volatile var track: LavalinkTrack? = null
    @Volatile var lyrics: Lyrics? = null
    /** Stretches of the current video without music. */
    @Volatile var silent: List<LongRange> = emptyList()
    @Volatile var searching = false
    @Volatile var offsetMs = 0L
    @Volatile var stoppedByUser = false
    @Volatile var failures = 0
    val retried: MutableSet<String> = java.util.concurrent.ConcurrentHashMap.newKeySet()
    private val history = LinkedHashSet<String>()

    /** Recently played addresses and titles, so autoplay does not go in circles. */
    @Synchronized
    fun remember(vararg keys: String?) {
        keys.filterNotNull().filter { it.isNotEmpty() }.forEach { history.remove(it); history.add(it) }
        while (history.size > 100) history.remove(history.first())
    }

    @Synchronized
    fun played(): Set<String> = history.toSet()

    var trackJob: Job? = null
    var idleJob: Job? = null

    val guildId get() = player.guildId

    @Synchronized
    fun jump(to: Long) = clock.jump(to)

    @Synchronized
    fun position(): Long = clock.position(player.position.inWholeMilliseconds, player.isPaused)
}
