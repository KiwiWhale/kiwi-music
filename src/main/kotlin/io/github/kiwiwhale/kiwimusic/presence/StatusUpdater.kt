package io.github.kiwiwhale.kiwimusic.presence

import io.github.kiwiwhale.kiwi.annotation.Component
import io.github.kiwiwhale.kiwi.annotation.OnStart
import io.github.kiwiwhale.kiwi.annotation.OnStop
import io.github.kiwiwhale.kiwi.discord.bot.ActivityType
import io.github.kiwiwhale.kiwi.discord.bot.DiscordBot
import io.github.kiwiwhale.kiwimusic.player.PlayerManager
import io.github.kiwiwhale.kiwimusic.util.quietly
import kotlinx.coroutines.*

/** Shows under the bot's name how many servers are listening right now. */
@Component
class StatusUpdater(private val bot: DiscordBot, private val players: PlayerManager) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @OnStart
    fun start() {
        scope.launch {
            var shown = ""
            var since = 0
            while (isActive) {
                val text = text(players.playingCount())
                // Sent again now and then, as a reconnect falls back to the starting text.
                if (text != shown || ++since >= 20) {
                    quietly("Status") {
                        bot.presence(text, ActivityType.CUSTOM)
                        shown = text
                        since = 0
                    }
                }
                delay(15_000)
            }
        }
    }

    @OnStop
    fun stop() = scope.cancel()

    companion object {
        const val WAITING = "🎧 신청곡 기다리는 중"

        fun text(playing: Int) = if (playing == 0) WAITING else "🎧 서버 ${playing}곳에서 노래 듣는 중"
    }
}
