package io.github.kiwiwhale.kiwimusic.command

import io.github.kiwiwhale.kiwi.annotation.Component
import io.github.kiwiwhale.kiwi.discord.annotation.Command
import io.github.kiwiwhale.kiwi.discord.bot.DiscordBot
import io.github.kiwiwhale.kiwimusic.card.InfoCards

@Component
class InfoCommands(private val bot: DiscordBot) {
    @Command("help", "사용법 보기")
    fun help() = InfoCards.help()

    @Command("about", "Kiwi Music 소개")
    fun about() = InfoCards.about(bot.guildCount)
}
