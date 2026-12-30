package io.github.kiwiwhale.kiwimusic.channel

import io.github.kiwiwhale.kiwi.annotation.Component
import io.github.kiwiwhale.kiwi.discord.client.DiscordClient
import io.github.kiwiwhale.kiwi.discord.entity.ChannelType
import io.github.kiwiwhale.kiwimusic.panel.IdlePanel
import io.github.kiwiwhale.kiwimusic.util.quietly
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

@Component
class MusicChannelService(private val client: DiscordClient, private val channels: MusicChannels) {
    suspend fun create(guildId: String, name: String): String {
        channels.get(guildId)?.let { old ->
            if (client.channels(guildId).any { it.id == old.channelId }) {
                // Running setup again renames the channel and redraws the panel.
                client.request("PATCH", "/channels/${old.channelId}", buildJsonObject { put("name", name) })
                quietly { client.edit(old.channelId, old.panelId, IdlePanel.view()) }
                return "전용 채널을 새로 고쳤어요\n<#${old.channelId}>"
            }
        }
        val channel = client.createChannel(
            guildId, name, ChannelType.TEXT,
            topic = "곡 제목이나 링크를 보내면 재생돼요. 보낸 메시지는 자동으로 지워져요.",
        )
        val panel = client.send(channel.id, IdlePanel.view())
        channels.set(guildId, MusicChannel(channel.id, panel.id))
        return "전용 채널을 만들었어요\n<#${channel.id}>"
    }

    fun unlink(guildId: String): String {
        if (channels.get(guildId) == null) return "!!지정된 전용 채널이 없어요"
        channels.remove(guildId)
        return "전용 채널 지정을 해제했어요"
    }
}
