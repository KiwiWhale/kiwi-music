package io.github.kiwiwhale.kiwimusic.command

import io.github.kiwiwhale.kiwimusic.card.Notice
import io.github.kiwiwhale.kiwimusic.card.LyricsCard
import io.github.kiwiwhale.kiwi.annotation.Component
import io.github.kiwiwhale.kiwi.discord.annotation.*
import io.github.kiwiwhale.kiwi.discord.context.CommandContext
import io.github.kiwiwhale.kiwi.discord.message.OutgoingMessage
import io.github.kiwiwhale.kiwi.discord.message.message
import io.github.kiwiwhale.kiwimusic.player.PlaybackStore
import io.github.kiwiwhale.kiwimusic.player.PlayerControls
import io.github.kiwiwhale.kiwimusic.player.PlayerManager

@Component
class LyricsCommands(private val players: PlayerManager, private val controls: PlayerControls,
    private val store: PlaybackStore,
) {
    @GuildOnly @Command("lyrics show", "현재 곡의 전체 가사 (나에게만 보임)")
    fun show(context: CommandContext): OutgoingMessage {
        val session = players.session(context.guildId!!)
        val track = session?.track ?: return Notice.of("!!재생 중인 곡이 없어요", private = true)
        val lyrics = session.lyrics ?: return Notice.of(
            if (session.searching) "가사를 찾는 중이에요" else "!!가사를 찾지 못했어요", private = true,
        )
        return message(LyricsCard.page(track, lyrics, 0))
    }

    @GuildOnly @Command("lyrics sync", "가사 싱크 조절(초). 가사가 늦으면 +, 빠르면 -")
    suspend fun sync(context: CommandContext, seconds: Double) = controls.run(context) {
        it.offsetMs = (seconds.coerceIn(-60.0, 60.0) * 1000).toLong()
        it.track?.let { track -> store.setOffset(it.guildId, track, it.offsetMs) }
        "가사 싱크를 ${it.offsetMs / 1000.0}초로 맞췄어요\n이 곡은 다음에도 같은 값으로 틀어요."
    }
}
