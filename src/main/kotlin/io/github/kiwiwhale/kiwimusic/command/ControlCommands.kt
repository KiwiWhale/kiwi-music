package io.github.kiwiwhale.kiwimusic.command

import io.github.kiwiwhale.kiwimusic.util.loopName
import io.github.kiwiwhale.kiwi.annotation.Component
import io.github.kiwiwhale.kiwi.discord.annotation.*
import io.github.kiwiwhale.kiwi.discord.context.CommandContext
import io.github.kiwiwhale.kiwi.discord.music.LoopMode
import io.github.kiwiwhale.kiwimusic.card.Notice
import io.github.kiwiwhale.kiwimusic.player.PlaybackStore
import io.github.kiwiwhale.kiwimusic.player.PlayerControls
import io.github.kiwiwhale.kiwimusic.player.PlayerManager
import io.github.kiwiwhale.kiwimusic.player.VoiceAccess
import io.github.kiwiwhale.kiwi.discord.message.OutgoingMessage
import io.github.kiwiwhale.kiwimusic.util.TimeFormat
import kotlin.time.Duration

@Component
class ControlCommands(
    private val controls: PlayerControls,
    private val store: PlaybackStore,
    private val players: PlayerManager,
    private val voice: VoiceAccess,
) {
    @GuildOnly @Command("autoplay", "대기열이 끝나면 비슷한 곡 이어 틀기")
    fun autoplay(context: CommandContext, enabled: Boolean): OutgoingMessage {
        val guildId = context.guildId!!
        // While music plays, only its listeners decide.
        if (players.session(guildId)?.player?.current != null && !voice.sharesChannel(guildId, context.user.id)) {
            return Notice.of("!!같은 음성 채널에 들어와 주세요", private = true)
        }
        store.setAutoplay(guildId, enabled)
        return Notice.of(if (enabled) "자동 재생을 켰어요" else "자동 재생을 껐어요", private = true)
    }

    @GuildOnly @Command("pause", "일시정지 / 다시 재생")
    suspend fun pause(context: CommandContext) = controls.togglePause(context)

    @GuildOnly @Command("skip", "현재 곡 건너뛰기")
    suspend fun skip(context: CommandContext) = controls.skip(context)

    @GuildOnly @Command("stop", "재생 정지 및 대기열 비우기")
    suspend fun stop(context: CommandContext) = controls.stop(context)

    @GuildOnly @Command("seek", "재생 위치 이동 (예: 1m 30s)")
    suspend fun seek(context: CommandContext, to: Duration) = controls.run(context) {
        it.player.seek(to)
        it.jump(to.inWholeMilliseconds)
        "${TimeFormat.time(to.inWholeMilliseconds)}로 이동했어요"
    }

    @GuildOnly @Command("volume", "볼륨 조절 (0~150)")
    suspend fun volume(context: CommandContext, percent: Int) = controls.run(context) {
        it.player.setVolume(percent.coerceIn(0, 150))
        "볼륨 ${it.player.volume}%"
    }

    @GuildOnly @Command("loop", "반복 모드 설정")
    suspend fun loop(context: CommandContext, mode: LoopMode) = controls.run(context) {
        it.player.loop = mode
        "${loopName(mode.name)}"
    }
}
