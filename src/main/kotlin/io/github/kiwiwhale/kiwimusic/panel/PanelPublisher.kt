package io.github.kiwiwhale.kiwimusic.panel

import kotlin.time.Duration.Companion.minutes
import io.github.kiwiwhale.kiwi.discord.message.LiveMessages
import io.github.kiwiwhale.kiwi.quietly
import io.github.kiwiwhale.kiwi.annotation.Component
import io.github.kiwiwhale.kiwi.discord.client.DiscordClient
import io.github.kiwiwhale.kiwi.discord.message.OutgoingMessage
import io.github.kiwiwhale.kiwimusic.channel.MusicChannels
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

private const val DISCORD_EPOCH = 1_420_070_400_000L
private val MAX_AGE = 50.minutes

/**
 * Keeps one panel per server. In a music channel it is a permanent message that gets edited;
 * anywhere else it is posted for a song and deleted afterwards.
 */
@Component
class PanelPublisher(
    private val client: DiscordClient,
    private val channels: MusicChannels,
    private val live: LiveMessages,
) {
    private val locks = ConcurrentHashMap<String, Mutex>()

    // Not cancellable: a message that was sent but whose id got lost could never be removed.
    private suspend fun locked(guildId: String, block: suspend () -> Unit) = withContext(NonCancellable) {
        locks.getOrPut(guildId) { Mutex() }.withLock { quietly("Panel") { block() } }
    }

    suspend fun show(guildId: String, fallbackChannelId: String, view: OutgoingMessage) = locked(guildId) {
        val home = channels.get(guildId)
        if (home != null) {
            removeTemporary(guildId)
            if (tooOld(home.panelId)) replace(guildId, home.channelId, home.panelId, view)
            else edit(guildId, home.channelId, home.panelId, view)
        } else {
            // Edited while it is young and in the same channel, posted again otherwise.
            live.show(key(guildId), fallbackChannelId, view, repostAfter = MAX_AGE)
        }
    }

    /** Moves a temporary panel to the bottom of the channel. A music channel's panel stays put. */
    suspend fun repost(guildId: String, channelId: String, view: OutgoingMessage) {
        locked(guildId) { removeTemporary(guildId) }
        show(guildId, channelId, view)
    }

    /** Nothing is playing any more. */
    suspend fun clear(guildId: String) = locked(guildId) {
        removeTemporary(guildId)
        channels.get(guildId)?.let { edit(guildId, it.channelId, it.panelId, IdlePanel.view()) }
    }

    /**
     * Discord lets a message over an hour old be edited only now and then, far too seldom for lyrics.
     * A message id holds the time it was made.
     */
    private fun tooOld(messageId: String): Boolean {
        val id = messageId.toLongOrNull() ?: return false
        return System.currentTimeMillis() - ((id shr 22) + DISCORD_EPOCH) > MAX_AGE.inWholeMilliseconds
    }

    /** Posts the new panel before removing the old one, so the channel is never empty. */
    private suspend fun replace(guildId: String, channelId: String, oldId: String, view: OutgoingMessage) {
        channels.set(guildId, channels.get(guildId)!!.copy(panelId = client.send(channelId, view).id))
        quietly { client.delete(channelId, oldId) }
    }

    private fun key(guildId: String) = "music.panel.$guildId"

    private suspend fun removeTemporary(guildId: String) {
        quietly("Panel") { live.remove(key(guildId)) }
    }

    private suspend fun edit(guildId: String, channelId: String, messageId: String, view: OutgoingMessage) {
        try {
            client.edit(channelId, messageId, view)
        } catch (e: Exception) {
            // Someone deleted the panel: post a new one.
            if (e.message?.contains("Unknown Message", ignoreCase = true) != true) throw e
            // Deleted by hand.
            channels.set(guildId, channels.get(guildId)!!.copy(panelId = client.send(channelId, view).id))
        }
    }
}
