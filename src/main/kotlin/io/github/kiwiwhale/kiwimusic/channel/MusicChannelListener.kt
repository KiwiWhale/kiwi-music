package io.github.kiwiwhale.kiwimusic.channel

import kotlin.time.Duration.Companion.seconds
import io.github.kiwiwhale.kiwi.discord.action.deleteAfter
import io.github.kiwiwhale.kiwi.quietly
import io.github.kiwiwhale.kiwimusic.card.AddedCard
import io.github.kiwiwhale.kiwimusic.card.Notice
import io.github.kiwiwhale.kiwi.annotation.Component
import io.github.kiwiwhale.kiwi.discord.annotation.Subscribe
import io.github.kiwiwhale.kiwi.discord.client.DiscordClient
import io.github.kiwiwhale.kiwi.discord.event.ChannelDelete
import io.github.kiwiwhale.kiwi.discord.event.GuildAvailable
import io.github.kiwiwhale.kiwi.discord.event.MessageCreate
import io.github.kiwiwhale.kiwimusic.panel.PanelPublisher
import io.github.kiwiwhale.kiwimusic.player.PlayService
import io.github.kiwiwhale.kiwimusic.player.PlayerManager
import java.util.concurrent.ConcurrentHashMap

/** In the music channel, a plain message is a song request. */
@Component
class MusicChannelListener(
    private val client: DiscordClient,
    private val channels: MusicChannels,
    private val playService: PlayService,
    private val players: PlayerManager,
    private val panels: PanelPublisher,
) {
    private val lastRequest = ConcurrentHashMap<String, Long>()

    @Subscribe
    suspend fun onMessage(event: MessageCreate) {
        val message = event.message
        val guildId = message.guildId ?: return
        val author = message.author ?: return
        if (author.bot || channels.get(guildId)?.channelId != message.channelId) return

        quietly { client.delete(message.channelId, message.id) }
        val query = message.content.trim()
        if (query.isEmpty()) return

        val now = System.currentTimeMillis()
        val before = lastRequest.put("$guildId:${author.id}", now)
        if (before != null && now - before < 2_000) return

        quietly {
            val answer = playService.play(guildId, author.id, message.channelId, query)
            val notice = if (answer.added != null) AddedCard.of(answer, author.id)
            else Notice.of("${answer.text}\n<@${author.id}>")
            client.send(message.channelId, notice).deleteAfter(6.seconds)
        }
    }

    /** After a restart the panel may still show the last song. */
    @Subscribe
    suspend fun onGuildAvailable(event: GuildAvailable) {
        if (players.session(event.id) == null) panels.clear(event.id)
    }

    @Subscribe
    fun onChannelDelete(event: ChannelDelete) {
        val guildId = event.channel.guildId ?: return
        if (channels.get(guildId)?.channelId == event.channel.id) channels.remove(guildId)
    }
}
