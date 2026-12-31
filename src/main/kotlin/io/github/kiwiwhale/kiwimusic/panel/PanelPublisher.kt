package io.github.kiwiwhale.kiwimusic.panel

import io.github.kiwiwhale.kiwi.annotation.Component
import io.github.kiwiwhale.kiwi.discord.client.DiscordClient
import io.github.kiwiwhale.kiwi.discord.message.OutgoingMessage
import io.github.kiwiwhale.kiwimusic.channel.MusicChannels
import io.github.kiwiwhale.kiwimusic.util.quietly
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

private const val DISCORD_EPOCH = 1_420_070_400_000L
private const val MAX_AGE_MS = 50 * 60_000L

/**
 * Keeps one panel per server. In a music channel it is a permanent message that gets edited;
 * anywhere else it is posted for a song and deleted afterwards.
 */
@Component
class PanelPublisher(private val client: DiscordClient, private val channels: MusicChannels) {
    private data class Posted(val channelId: String, val messageId: String)

    private val posted = ConcurrentHashMap<String, Posted>()
    private val locks = ConcurrentHashMap<String, Mutex>()

    // Not cancellable: a message that was sent but whose id got lost could never be removed.
    private suspend fun locked(guildId: String, block: suspend () -> Unit) = withContext(NonCancellable) {
        locks.getOrPut(guildId) { Mutex() }.withLock { quietly(block = block) }
    }

    suspend fun show(guildId: String, fallbackChannelId: String, view: OutgoingMessage) = locked(guildId) {
        val home = channels.get(guildId)
        if (home != null) {
            removeTemporary(guildId)
            if (tooOld(home.panelId)) replace(guildId, home.channelId, home.panelId, view)
            else edit(guildId, home.channelId, home.panelId, view)
        } else {
            val old = posted[guildId]
            if (old != null && old.channelId == fallbackChannelId && !tooOld(old.messageId)) {
                client.edit(old.channelId, old.messageId, view)
            } else {
                removeTemporary(guildId)
                posted[guildId] = Posted(fallbackChannelId, client.send(fallbackChannelId, view).id)
            }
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
        return System.currentTimeMillis() - ((id shr 22) + DISCORD_EPOCH) > MAX_AGE_MS
    }

    /** Posts the new panel before removing the old one, so the channel is never empty. */
    private suspend fun replace(guildId: String, channelId: String, oldId: String, view: OutgoingMessage) {
        channels.set(guildId, channels.get(guildId)!!.copy(panelId = client.send(channelId, view).id))
        quietly { client.delete(channelId, oldId) }
    }

    private suspend fun removeTemporary(guildId: String) {
        posted.remove(guildId)?.let { quietly { client.delete(it.channelId, it.messageId) } }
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
