package io.github.kiwiwhale.kiwimusic.player

import io.github.kiwiwhale.kiwi.annotation.Component
import io.github.kiwiwhale.kiwi.discord.annotation.Subscribe
import io.github.kiwiwhale.kiwi.discord.bot.DiscordBot
import io.github.kiwiwhale.kiwi.discord.event.VoiceStateUpdate
import io.github.kiwiwhale.kiwimusic.util.quietly
import kotlinx.coroutines.*
import java.util.concurrent.ConcurrentHashMap
import kotlin.time.Duration.Companion.milliseconds

// Just long enough not to react to someone switching channels and back.
private const val WAIT = 1_500L

/** Leaves as soon as nobody but bots is left in the voice channel. */
@Component
class AloneListener(private val bot: DiscordBot, private val voice: VoiceAccess, private val players: PlayerManager) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val leaving = ConcurrentHashMap<String, Job>()

    @Subscribe
    fun onVoice(event: VoiceStateUpdate) {
        val guildId = event.guildId ?: return
        if (!alone(guildId)) {
            leaving.remove(guildId)?.cancel()
            return
        }
        leaving.computeIfAbsent(guildId) {
            println("[퇴장] 음성 채널에 아무도 없어요.")
            scope.launch {
                delay(WAIT.milliseconds)
                // Removed first: our own leaving raises another event.
                leaving.remove(guildId)
                if (alone(guildId)) quietly {
                    println("[퇴장] 음성 채널에서 나갑니다.")
                    players.leave(guildId)
                }
            }
        }
    }

    private fun alone(guildId: String): Boolean {
        val channel = voice.botChannel(guildId) ?: return false
        return bot.cache.voiceMembers(channel).none { !it.user.bot }
    }
}
