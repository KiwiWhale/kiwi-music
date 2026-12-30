package io.github.kiwiwhale.kiwimusic.command

import io.github.kiwiwhale.kiwi.annotation.Component
import io.github.kiwiwhale.kiwi.discord.annotation.Command
import io.github.kiwiwhale.kiwi.discord.annotation.GuildOnly
import io.github.kiwiwhale.kiwi.discord.annotation.RequireBotPermission
import io.github.kiwiwhale.kiwi.discord.annotation.RequirePermission
import io.github.kiwiwhale.kiwi.discord.context.CommandContext
import io.github.kiwiwhale.kiwi.discord.entity.Permission
import io.github.kiwiwhale.kiwi.discord.message.OutgoingMessage
import io.github.kiwiwhale.kiwimusic.card.Notice
import io.github.kiwiwhale.kiwimusic.channel.MusicChannelService

@Component
class ChannelCommands(private val service: MusicChannelService) {
    @GuildOnly
    @RequirePermission(Permission.MANAGE_CHANNELS)
    @RequireBotPermission(Permission.MANAGE_CHANNELS, Permission.MANAGE_MESSAGES)
    @Command("channel setup", "음악 전용 채널 만들기")
    suspend fun setup(context: CommandContext, name: String = "🥝ㅣkiwi-music"): OutgoingMessage {
        context.defer(ephemeral = true)
        return Notice.of(service.create(context.guildId!!, name.take(100)))
    }

    @GuildOnly
    @RequirePermission(Permission.MANAGE_CHANNELS)
    @Command("channel remove", "전용 채널 지정 해제 (채널은 삭제하지 않음)")
    fun remove(context: CommandContext): OutgoingMessage =
        Notice.of(service.unlink(context.guildId!!), private = true)
}
