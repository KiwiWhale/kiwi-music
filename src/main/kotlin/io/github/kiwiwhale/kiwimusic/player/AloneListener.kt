package io.github.kiwiwhale.kiwimusic.player

import io.github.kiwiwhale.kiwi.annotation.Component
import io.github.kiwiwhale.kiwi.discord.annotation.Subscribe
import io.github.kiwiwhale.kiwi.discord.event.VoiceEmpty

/** Leaves as soon as nobody but bots is left in the voice channel. */
@Component
class AloneListener(private val players: PlayerManager) {
    @Subscribe
    suspend fun onEmpty(event: VoiceEmpty) {
        println("[퇴장] 음성 채널에 아무도 없어서 나갑니다.")
        players.leave(event.guildId)
    }
}
