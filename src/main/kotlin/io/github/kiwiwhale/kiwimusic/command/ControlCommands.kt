package io.github.kiwiwhale.kiwimusic.command

import io.github.kiwiwhale.kiwi.annotation.Component
import io.github.kiwiwhale.kiwi.discord.annotation.Command
import io.github.kiwiwhale.kiwi.discord.annotation.GuildOnly
import io.github.kiwiwhale.kiwi.discord.context.CommandContext
import io.github.kiwiwhale.kiwi.discord.music.LoopMode
import io.github.kiwiwhale.kiwimusic.player.PlayerControls
import io.github.kiwiwhale.kiwimusic.util.TimeFormat
import io.github.kiwiwhale.kiwimusic.util.loopName
import kotlin.time.Duration

@Component
class ControlCommands(private val controls: PlayerControls) {
    @GuildOnly @Command("pause", "일시정지 / 다시 재생")
    suspend fun pause(context: CommandContext) = controls.togglePause(context)

    @GuildOnly @Command("skip", "현재 곡 건너뛰기")
    suspend fun skip(context: CommandContext) = controls.skip(context)

    @GuildOnly @Command("stop", "재생 정지 및 대기열 비우기")
    suspend fun stop(context: CommandContext) = controls.stop(context)

    @GuildOnly @Command("seek", "재생 위치 이동 (예: 1m 30s)")
    suspend fun seek(context: CommandContext, to: Duration) = controls.run(context) {
        it.player.seek(to)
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
        loopName(mode.name)
    }
}
