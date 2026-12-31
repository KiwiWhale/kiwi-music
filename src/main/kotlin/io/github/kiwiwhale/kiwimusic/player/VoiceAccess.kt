package io.github.kiwiwhale.kiwimusic.player

import io.github.kiwiwhale.kiwi.annotation.Component
import io.github.kiwiwhale.kiwi.discord.bot.DiscordBot

@Component
class VoiceAccess(private val bot: DiscordBot) {
    fun botChannel(guildId: String): String? =
        bot.cache.self?.id?.let { bot.cache.voiceState(guildId, it)?.channelId }

    fun userChannel(guildId: String, userId: String): String? = bot.cache.voiceState(guildId, userId)?.channelId

    fun hasListeners(channelId: String): Boolean = bot.cache.voiceMembers(channelId).any { !it.user.bot }

    fun sharesChannel(guildId: String, userId: String): Boolean {
        val user = userChannel(guildId, userId) ?: return false
        return user == botChannel(guildId)
    }
}
